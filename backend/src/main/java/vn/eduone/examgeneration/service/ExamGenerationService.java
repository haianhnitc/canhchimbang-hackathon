package vn.eduone.examgeneration.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.dto.response.ExamResponseDTO;
import vn.eduone.examgeneration.entity.ExamBlueprint;
import vn.eduone.examgeneration.entity.LiteratureStimuliBank;
import vn.eduone.examgeneration.entity.PromptExecutionLog;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.entity.Question;
import vn.eduone.examgeneration.entity.Stimulus;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorClient;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorMapper;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.GenerateRequest;
import vn.eduone.examgeneration.gemini.ExamGenerationMapper;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload.QuestionPayload;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload.StimulusPayload;
import vn.eduone.examgeneration.gemini.dto.GenerationEvent;
import vn.eduone.examgeneration.gemini.dto.PromptRequest;
import vn.eduone.examgeneration.llm.ExamGenerationLlmClient;
import vn.eduone.logging.LokiLoggerUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamGenerationService {

    private static final int QUESTIONS_PER_ITERATION = 10;
    private static final String TOTAL_QUESTIONS_PARAM = "total_questions";
    private static final String LEGACY_QUESTION_COUNT_PARAM = "question_count";
    private static final String TOTAL_FIGURES_PARAM = "total_figures";
    private static final String TOTAL_TABLES_PARAM = "total_table";

    private final ObjectMapper objectMapper;
    private final ExamGeneratorClient examGeneratorClient;
    private final ExamBlueprintService examBlueprintService;
    private final PromptTemplateService promptTemplateService;
    private final PromptExecutionLogService promptExecutionLogService;
    private final StimulusService stimulusService;
    private final QuestionService questionService;
    private final LiteratureStimuliBankService literatureStimuliBankService;
    private final LokiLoggerUtil lokiLoggerUtil;
    private final SystemConfigService systemConfigService;
    @Qualifier("examGenerationExecutor")
    private final Executor examGenerationExecutor;

    @Transactional
    public List<ExamResponseDTO> generateExam(Long jobId, List<PromptRequest> requests) {
        return generateExam(jobId, requests, true, buildOptions(null, null, null, null), event -> {});
    }

    @Transactional
    public List<ExamResponseDTO> generateExam(Long jobId, List<PromptRequest> requests,
                                              Boolean includeDetailedSolutions) {
        return generateExam(jobId, requests, includeDetailedSolutions, buildOptions(null, null, null, null), event -> {});
    }

    @Transactional
    public List<ExamResponseDTO> generateExam(Long jobId, List<PromptRequest> requests,
                                              Boolean includeDetailedSolutions,
                                              GenerationOptions options) {
        return generateExam(jobId, requests, includeDetailedSolutions, options, event -> {});
    }

    @Transactional
    public List<ExamResponseDTO> generateExam(Long jobId, List<PromptRequest> requests,
                                              Boolean includeDetailedSolutions,
                                              GenerationOptions options,
                                              Consumer<GenerationEvent> onEvent) {
        List<PromptRequest> expandedRequests = planRequestsForGeneration(requests, options);
        Map<Long, Integer> iterationCounter = new HashMap<>();
        int total = expandedRequests.size();

        onEvent.accept(GenerationEvent.started(total));

        List<CompletableFuture<PromptExecutionResult>> futures = new ArrayList<>();
        for (int i = 0; i < expandedRequests.size(); i++) {
            PromptRequest request = expandedRequests.get(i);
            int iterationIndex = iterationCounter.merge(request.getPromptTemplateId(), 1, Integer::sum);
            final int promptIndex = i;
            final int promptIterationIndex = iterationIndex;
            futures.add(CompletableFuture.supplyAsync(() -> new PromptExecutionResult(
                    promptIndex,
                    executeOnePrompt(jobId, request, promptIterationIndex, promptIndex, total,
                            Boolean.TRUE.equals(includeDetailedSolutions), onEvent)
            ), examGenerationExecutor));
        }

        List<ExamResponseDTO> orderedResults = awaitPromptResults(jobId, expandedRequests, futures, total, onEvent);

        onEvent.accept(GenerationEvent.completed(total, orderedResults));
        return orderedResults;
    }

    private List<ExamResponseDTO> awaitPromptResults(Long jobId,
                                                     List<PromptRequest> expandedRequests,
                                                     List<CompletableFuture<PromptExecutionResult>> futures,
                                                     int total,
                                                     Consumer<GenerationEvent> onEvent) {
        CompletableFuture<Void> all = CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
        try {
            all.join();
        } catch (CompletionException ex) {
            futures.forEach(future -> future.cancel(true));

            RuntimeException runtimeException = unwrapRuntimeException(ex);
            PromptFailureContext failureContext = findFailureContext(futures, expandedRequests, total);
            if (failureContext != null) {
                lokiLoggerUtil.error(ExamGenerationService.class,
                        "Prompt execution failed during exam generation",
                        lokiLoggerUtil.context(
                                "jobId", jobId,
                                "promptTemplateId", failureContext.request().getPromptTemplateId(),
                                "iterationIndex", failureContext.iterationIndex(),
                                "promptIndex", failureContext.promptIndex()
                        ),
                        runtimeException);
                onEvent.accept(GenerationEvent.error(failureContext.promptIndex(), total,
                        "Prompt " + (failureContext.promptIndex() + 1) + " failed: " + runtimeException.getMessage()));
            } else {
                onEvent.accept(GenerationEvent.error(null, total,
                        "Exam generation failed: " + runtimeException.getMessage()));
            }
            throw runtimeException;
        }

        List<ExamResponseDTO> orderedResults = new ArrayList<>();
        PromptExecutionResult[] resultArray = new PromptExecutionResult[futures.size()];
        for (CompletableFuture<PromptExecutionResult> future : futures) {
            PromptExecutionResult result = future.join();
            resultArray[result.index()] = result;
        }
        for (PromptExecutionResult result : resultArray) {
            if (result != null) {
                orderedResults.add(result.dto());
            }
        }
        return orderedResults;
    }

    private PromptFailureContext findFailureContext(List<CompletableFuture<PromptExecutionResult>> futures,
                                                    List<PromptRequest> expandedRequests,
                                                    int total) {
        Map<Long, Integer> iterationCounter = new HashMap<>();
        for (int i = 0; i < futures.size(); i++) {
            CompletableFuture<PromptExecutionResult> future = futures.get(i);
            PromptRequest request = expandedRequests.get(i);
            int iterationIndex = iterationCounter.merge(request.getPromptTemplateId(), 1, Integer::sum);
            if (future.isCompletedExceptionally()) {
                return new PromptFailureContext(i, iterationIndex, request);
            }
        }
        return null;
    }

    private RuntimeException unwrapRuntimeException(Throwable throwable) {
        Throwable current = throwable;
        while (current instanceof CompletionException && current.getCause() != null) {
            current = current.getCause();
        }
        if (current instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        return new RuntimeException(current != null ? current.getMessage() : "Unknown exam generation error", current);
    }

    private ExamResponseDTO executeOnePrompt(Long jobId, PromptRequest request, int iterationIndex,
                                             int index, int total,
                                             boolean includeDetailedSolutions,
                                             Consumer<GenerationEvent> onEvent) {
        onEvent.accept(GenerationEvent.promptStarted(index, total,
                request.getPromptTemplateId(), iterationIndex));

        PromptTemplate template = promptTemplateService.findById(request.getPromptTemplateId());
        PromptExecutionLog execLog = promptExecutionLogService.createLog(
                jobId, null, template, iterationIndex, iterationIndex);

        GenerateRequest generatorRequest = buildExamGeneratorRequest(template, request);
        String renderedPrompt = serializeGeneratorRequest(generatorRequest);
        GeminiExamPayload payload;

        try {
            ExamGeneratorClient.Result result = examGeneratorClient.generateExam(generatorRequest);
            payload = ExamGeneratorMapper.toPayload(objectMapper, template, request, result.response().getData());
            promptExecutionLogService.updateSuccess(execLog.getId(), renderedPrompt, result.rawResponse());
        } catch (Exception ex) {
            log.error("Exam generator failed for templateId={} iteration={}",
                    request.getPromptTemplateId(), iterationIndex, ex);
            lokiLoggerUtil.error(ExamGenerationService.class,
                    "Exam generator execution failed",
                    lokiLoggerUtil.context(
                            "jobId", jobId,
                            "promptTemplateId", request.getPromptTemplateId(),
                            "iterationIndex", iterationIndex
                    ),
                    ex);
            promptExecutionLogService.updateFailed(execLog.getId(), renderedPrompt, ex.getMessage());
            throw new RuntimeException("Exam generation failed: " + ex.getMessage(), ex);
        }

        int qCount = payload.getQuestions() != null ? payload.getQuestions().size() : 0;
        int sCount = payload.getStimuli() != null ? payload.getStimuli().size() : 0;
        onEvent.accept(GenerationEvent.textDone(index, total, qCount, sCount));

        generateImagesForPayload(payload, index, total, onEvent);

        onEvent.accept(GenerationEvent.saving(index, total));
        persistEntities(payload);

        ExamResponseDTO dto = ExamGenerationMapper.toExamResponseDTO(payload);
        onEvent.accept(GenerationEvent.promptDone(index, total, dto));
        return dto;
    }

    private GenerateRequest buildExamGeneratorRequest(PromptTemplate template, PromptRequest request) {
        Map<String, String> params = request != null ? request.getParams() : null;
        Integer numQuestions = extractTotalQuestions(request);

        return GenerateRequest.builder()
                .topic(template != null ? template.getSystemPrompt() : null)
                .numQuestions(numQuestions)
                .mc(numQuestions)
                .figure(extractNonNegativeInt(params, TOTAL_FIGURES_PARAM))
                .table(extractNonNegativeInt(params, TOTAL_TABLES_PARAM))
                .easy(extractIntByAliases(params,
                        "difficulty_level_1", "difficulty_1", "level_1", "level1", "muc_1", "easy"))
                .medium(extractIntByAliases(params,
                        "difficulty_level_2", "difficulty_2", "level_2", "level2", "muc_2", "medium"))
                .hard(extractIntByAliases(params,
                        "difficulty_level_3", "difficulty_3", "level_3", "level3", "muc_3", "hard"))
                .debug(false)
                .build();
    }

    private String serializeGeneratorRequest(GenerateRequest request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (Exception ex) {
            return "[exam generator request unavailable] " + ex.getMessage();
        }
    }

    private Integer extractTotalQuestions(PromptRequest request) {
        if (request == null || request.getParams() == null) {
            return null;
        }
        String raw = request.getParams().get(TOTAL_QUESTIONS_PARAM);
        if (raw == null || raw.isBlank()) {
            raw = request.getParams().get(LEGACY_QUESTION_COUNT_PARAM);
        }
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer extractIntByAliases(Map<String, String> params, String... aliases) {
        if (params == null || aliases == null) {
            return null;
        }
        for (String alias : aliases) {
            if (alias == null) {
                continue;
            }
            String raw = params.get(alias);
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                return Integer.parseInt(raw.trim());
            } catch (NumberFormatException ignored) {
                // Try the next alias.
            }
        }
        return null;
    }

    public GenerationOptions buildOptions(String examType,
                                          List<String> pricingAttributes,
                                          Integer figure,
                                          Integer table) {
        ExamBlueprint blueprint = findBlueprintByExamType(examType);
        boolean allowImageGeneration = blueprint == null || Boolean.TRUE.equals(blueprint.getAllowImageGeneration());
        int defaultFigureRatioPercent = blueprint != null && blueprint.getDefaultFigureRatioPercent() != null
                ? Math.max(0, Math.min(100, blueprint.getDefaultFigureRatioPercent()))
                : 20;
        return new GenerationOptions(
                examType,
                pricingAttributes != null ? List.copyOf(pricingAttributes) : List.of(),
                normalizeNullableCount(figure),
                normalizeNullableCount(table),
                allowImageGeneration,
                defaultFigureRatioPercent);
    }

    public boolean shouldGenerateImagesByDefault(String examType, List<String> pricingAttributes) {
        GenerationOptions options = buildOptions(examType, pricingAttributes, null, null);
        return options.allowImageGeneration() && containsGenerateImage(options.pricingAttributes());
    }

    public boolean hasAnyFigureRequest(List<PromptRequest> requests, GenerationOptions options) {
        return resolvePromptPlans(requests, options).stream()
                .map(ResolvedPromptPlan::figureCount)
                .anyMatch(count -> count != null && count > 0);
    }

    List<PromptRequest> planRequestsForGeneration(List<PromptRequest> requests, GenerationOptions options) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<ResolvedPromptPlan> resolvedPlans = resolvePromptPlans(requests, options);
        List<PromptRequest> expanded = new ArrayList<>();
        for (ResolvedPromptPlan plan : resolvedPlans) {
            PromptRequest request = plan.request();
            Integer totalQuestions = plan.totalQuestions();
            if (totalQuestions == null || totalQuestions <= QUESTIONS_PER_ITERATION) {
                expanded.add(copyRequest(request, withResolvedCounts(
                        request != null ? request.getParams() : null,
                        totalQuestions,
                        plan.figureCount(),
                        plan.tableCount())));
                continue;
            }

            List<Integer> splitQuestionCounts = splitQuestionCounts(totalQuestions);
            List<Integer> splitFigureCounts = distributeByWeights(plan.figureCount(), splitQuestionCounts);
            List<Integer> splitTableCounts = distributeByWeights(plan.tableCount(), splitQuestionCounts);
            for (int i = 0; i < splitQuestionCounts.size(); i++) {
                Integer splitCount = splitQuestionCounts.get(i);
                expanded.add(copyRequest(request, withSplitQuestionCount(
                        request != null ? request.getParams() : null,
                        splitCount,
                        splitFigureCounts.get(i),
                        splitTableCounts.get(i))));
            }
        }
        return expanded;
    }

    private List<Integer> splitQuestionCounts(int totalQuestions) {
        List<Integer> splits = new ArrayList<>();
        int fullIterations = totalQuestions / QUESTIONS_PER_ITERATION;
        int remainder = totalQuestions % QUESTIONS_PER_ITERATION;

        for (int i = 0; i < fullIterations; i++) {
            splits.add(QUESTIONS_PER_ITERATION);
        }
        if (remainder > 0) {
            splits.add(remainder);
        }

        if (splits.isEmpty()) {
            splits.add(totalQuestions);
        }
        return splits;
    }

    private PromptRequest copyRequest(PromptRequest request, Map<String, String> params) {
        if (request == null) {
            return PromptRequest.builder().params(params != null ? new HashMap<>(params) : new HashMap<>()).build();
        }
        return PromptRequest.builder()
                .promptTemplateId(request.getPromptTemplateId())
                .sectionCode(request.getSectionCode())
                .subjectName(request.getSubjectName())
                .params(params != null ? new HashMap<>(params) : new HashMap<>())
                .build();
    }

    private Map<String, String> withResolvedCounts(Map<String, String> params,
                                                   Integer questionCount,
                                                   Integer figureCount,
                                                   Integer tableCount) {
        Map<String, String> resolvedParams = new HashMap<>();
        if (params != null) {
            resolvedParams.putAll(params);
        }
        if (questionCount != null) {
            String questionValue = String.valueOf(questionCount);
            resolvedParams.put(TOTAL_QUESTIONS_PARAM, questionValue);
            resolvedParams.put(LEGACY_QUESTION_COUNT_PARAM, questionValue);
        }
        if (figureCount != null) {
            resolvedParams.put(TOTAL_FIGURES_PARAM, String.valueOf(figureCount));
        }
        if (tableCount != null) {
            resolvedParams.put(TOTAL_TABLES_PARAM, String.valueOf(tableCount));
        }
        return resolvedParams;
    }

    private Map<String, String> withSplitQuestionCount(Map<String, String> params,
                                                       int splitQuestionCount,
                                                       Integer splitFigureCount,
                                                       Integer splitTableCount) {
        Map<String, String> batchParams = new HashMap<>();
        if (params != null) {
            batchParams.putAll(params);
        }
        String splitValue = String.valueOf(splitQuestionCount);
        batchParams.put(TOTAL_QUESTIONS_PARAM, splitValue);
        batchParams.put(LEGACY_QUESTION_COUNT_PARAM, splitValue);
        if (splitFigureCount != null) {
            batchParams.put(TOTAL_FIGURES_PARAM, String.valueOf(splitFigureCount));
        }
        if (splitTableCount != null) {
            batchParams.put(TOTAL_TABLES_PARAM, String.valueOf(splitTableCount));
        }
        return batchParams;
    }

    private List<ResolvedPromptPlan> resolvePromptPlans(List<PromptRequest> requests, GenerationOptions options) {
        List<PromptPlanDraft> drafts = new ArrayList<>();
        List<Integer> figureDistributionIndexes = new ArrayList<>();
        List<Integer> figureWeights = new ArrayList<>();
        List<Integer> tableDistributionIndexes = new ArrayList<>();
        List<Integer> tableWeights = new ArrayList<>();

        for (PromptRequest request : requests) {
            Integer totalQuestions = extractTotalQuestions(request);
            Map<String, String> params = request != null ? request.getParams() : null;

            Integer explicitFigure = extractNonNegativeInt(params, TOTAL_FIGURES_PARAM);
            Integer explicitTable = extractNonNegativeInt(params, TOTAL_TABLES_PARAM);

            Integer figureCount = normalizeFigureCount(explicitFigure, totalQuestions, options);
            Integer tableCount = explicitTable != null ? explicitTable : null;

            PromptPlanDraft draft = new PromptPlanDraft(request, totalQuestions, figureCount, tableCount);
            int draftIndex = drafts.size();
            drafts.add(draft);

            if (explicitFigure == null && options.figure() != null) {
                figureDistributionIndexes.add(draftIndex);
                figureWeights.add(weightForDistribution(totalQuestions));
            }
            if (explicitTable == null && options.table() != null) {
                tableDistributionIndexes.add(draftIndex);
                tableWeights.add(weightForDistribution(totalQuestions));
            }
        }

        applyDistributedCounts(drafts, figureDistributionIndexes, figureWeights, options.figure(), true);
        applyDistributedCounts(drafts, tableDistributionIndexes, tableWeights, options.table(), false);

        List<ResolvedPromptPlan> resolved = new ArrayList<>();
        for (PromptPlanDraft draft : drafts) {
            Integer figureCount = draft.figureCount();
            if (figureCount == null) {
                figureCount = normalizeFigureCount(null, draft.totalQuestions(), options);
            }
            Integer tableCount = draft.tableCount();
            if (tableCount == null) {
                tableCount = 0;
            }
            resolved.add(new ResolvedPromptPlan(draft.request(), draft.totalQuestions(), figureCount, tableCount));
        }
        return resolved;
    }

    private void applyDistributedCounts(List<PromptPlanDraft> drafts,
                                        List<Integer> draftIndexes,
                                        List<Integer> weights,
                                        Integer totalCount,
                                        boolean figureDistribution) {
        if (totalCount == null || draftIndexes.isEmpty()) {
            return;
        }

        List<Integer> distributed = distributeByWeights(totalCount, weights);
        for (int i = 0; i < draftIndexes.size(); i++) {
            PromptPlanDraft draft = drafts.get(draftIndexes.get(i));
            if (figureDistribution) {
                draft.setFigureCount(distributed.get(i));
            } else {
                draft.setTableCount(distributed.get(i));
            }
        }
    }

    private Integer normalizeFigureCount(Integer explicitFigure, Integer totalQuestions, GenerationOptions options) {
        if (!options.allowImageGeneration()) {
            return 0;
        }
        if (explicitFigure != null) {
            return explicitFigure;
        }
        if (options.figure() != null) {
            return null;
        }
        if (!containsGenerateImage(options.pricingAttributes())) {
            return 0;
        }
        if (totalQuestions == null || totalQuestions <= 0) {
            return 0;
        }
        double rawValue = totalQuestions * (options.defaultFigureRatioPercent() / 100.0d);
        int rounded = (int) Math.round(rawValue);
        if (rounded <= 0 && options.defaultFigureRatioPercent() > 0) {
            return 1;
        }
        return rounded;
    }

    private int weightForDistribution(Integer totalQuestions) {
        return totalQuestions != null && totalQuestions > 0 ? totalQuestions : 1;
    }

    private List<Integer> distributeByWeights(Integer totalCount, List<Integer> weights) {
        if (weights == null || weights.isEmpty()) {
            return List.of();
        }

        int sanitizedTotal = Math.max(0, totalCount != null ? totalCount : 0);
        int weightSum = weights.stream().mapToInt(weight -> Math.max(0, weight != null ? weight : 0)).sum();
        if (sanitizedTotal == 0) {
            return weights.stream().map(weight -> 0).toList();
        }
        if (weightSum <= 0) {
            weightSum = weights.size();
            weights = weights.stream().map(weight -> 1).toList();
        }

        List<DistributionSlot> slots = new ArrayList<>();
        int allocated = 0;
        for (int i = 0; i < weights.size(); i++) {
            int weight = Math.max(0, weights.get(i) != null ? weights.get(i) : 0);
            double exact = sanitizedTotal * (weight / (double) weightSum);
            int base = (int) Math.floor(exact);
            allocated += base;
            slots.add(new DistributionSlot(i, base, exact - base));
        }

        int remaining = sanitizedTotal - allocated;
        slots.sort((left, right) -> {
            int remainderCompare = Double.compare(right.remainder(), left.remainder());
            if (remainderCompare != 0) {
                return remainderCompare;
            }
            return Integer.compare(left.index(), right.index());
        });
        for (int i = 0; i < remaining; i++) {
            DistributionSlot slot = slots.get(i % slots.size());
            slot.setValue(slot.value() + 1);
        }
        slots.sort((left, right) -> Integer.compare(left.index(), right.index()));
        return slots.stream().map(DistributionSlot::value).toList();
    }

    private Integer extractNonNegativeInt(Map<String, String> params, String key) {
        if (params == null || key == null) {
            return null;
        }
        String raw = params.get(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Math.max(0, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer normalizeNullableCount(Integer value) {
        return value == null ? null : Math.max(0, value);
    }

    private ExamBlueprint findBlueprintByExamType(String examType) {
        if (examType == null || examType.isBlank()) {
            return null;
        }
        try {
            return examBlueprintService.findByCode(examType.trim());
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private boolean containsGenerateImage(List<String> pricingAttributes) {
        if (pricingAttributes == null || pricingAttributes.isEmpty()) {
            return false;
        }

        return pricingAttributes.stream()
                .filter(java.util.Objects::nonNull)
                .map(value -> value.toUpperCase(Locale.ROOT))
                .anyMatch(value -> value.contains("GENERATE_IMAGE"));
    }

    private void persistEntities(GeminiExamPayload payload) {
        Map<String, Stimulus> savedStimuli = new HashMap<>();
        if (payload.getStimuli() != null) {
            for (StimulusPayload sp : payload.getStimuli()) {
                try {
                    Stimulus saved = stimulusService.save(ExamGenerationMapper.toStimulusEntity(sp));
                    savedStimuli.put(sp.getId(), saved);
                } catch (Exception ex) {
                    log.error("Could not persist stimulus llmId={}: {}", sp.getId(), ex.getMessage());
                    lokiLoggerUtil.error(ExamGenerationService.class,
                            "Could not persist stimulus generated by exam generator",
                            lokiLoggerUtil.context("stimulusLlmId", sp.getId()),
                            ex);
                }
            }
        }
        if (payload.getQuestions() != null) {
            for (QuestionPayload qp : payload.getQuestions()) {
                try {
                    Question savedQuestion = questionService.save(
                            ExamGenerationMapper.toQuestionEntity(qp, savedStimuli));
                    qp.setId(savedQuestion.getId());
                } catch (Exception ex) {
                    log.error("Could not persist question llmId={}: {}", qp.getId(), ex.getMessage());
                    lokiLoggerUtil.error(ExamGenerationService.class,
                            "Could not persist question generated by exam generator",
                            lokiLoggerUtil.context("questionLlmId", qp.getId()),
                            ex);
                }
            }
        }
    }

    void generateImagesForPayload(GeminiExamPayload payload,
                                  int promptIndex, int promptTotal,
                                  Consumer<GenerationEvent> onEvent) {
        if (payload == null) {
            return;
        }

        ExamGenerationLlmClient imageClient = resolveImageClient();
        if (imageClient == null) {
            return;
        }

        List<FigureContentTask> imageTasks = collectFigureContentTasks(payload);

        for (int i = 0; i < imageTasks.size(); i++) {
            FigureContentTask task = imageTasks.get(i);
            int imageCurrent = i + 1;
            int imageTotal = imageTasks.size();

            onEvent.accept(GenerationEvent.imageGenerating(
                    promptIndex, promptTotal, task.referenceId(), imageCurrent, imageTotal));

            try {
                task.replaceWith(imageClient.generateImage(task.rawFigureContent()));
                onEvent.accept(GenerationEvent.imageDone(
                        promptIndex, promptTotal, task.referenceId(), imageCurrent, imageTotal));
            } catch (UnsupportedOperationException ex) {
                lokiLoggerUtil.warn(ExamGenerationService.class,
                        "Selected image client does not support image generation",
                        lokiLoggerUtil.context("provider", imageClient.getProviderKey(), "referenceId", task.referenceId()),
                        ex);
                return;
            } catch (Exception ex) {
                log.warn("Image generation failed for figure reference id={}, keeping original figure content. Error: {}",
                        task.referenceId(), ex.getMessage());
                lokiLoggerUtil.warn(ExamGenerationService.class,
                        "Image generation failed for generated figure content",
                        lokiLoggerUtil.context("provider", imageClient.getProviderKey(), "referenceId", task.referenceId()),
                        ex);
                onEvent.accept(GenerationEvent.error(promptIndex, promptTotal,
                        "Image generation failed for figure reference id=" + task.referenceId() + ": " + ex.getMessage()));
            }
        }
    }

    private List<FigureContentTask> collectFigureContentTasks(GeminiExamPayload payload) {
        List<FigureContentTask> tasks = new ArrayList<>();

        if (payload.getStimuli() != null) {
            for (int i = 0; i < payload.getStimuli().size(); i++) {
                StimulusPayload stimulus = payload.getStimuli().get(i);
                if (requiresImageGeneration(stimulus)) {
                    tasks.add(new FigureContentTask(
                            -1,
                            stimulus.getContent().getFigureContent(),
                            replacement -> stimulus.getContent().setFigureContent(replacement)));
                }
            }
        }

        if (payload.getQuestions() != null) {
            for (int i = 0; i < payload.getQuestions().size(); i++) {
                QuestionPayload question = payload.getQuestions().get(i);
                if (requiresImageGeneration(question)) {
                    int referenceId = question.getId() != null ? question.getId() : -(i + 1);
                    tasks.add(new FigureContentTask(
                            referenceId,
                            question.getFigureContent(),
                            question::setFigureContent));
                }
            }
        }

        return tasks;
    }

    private ExamGenerationLlmClient resolveImageClient() {
        try {
            ExamGenerationLlmClient activeClient = systemConfigService.resolveClient(null);
            if ("GEMINI".equalsIgnoreCase(activeClient.getProviderKey())) {
                return activeClient;
            }
        } catch (Exception ex) {
            lokiLoggerUtil.warn(ExamGenerationService.class,
                    "Failed to resolve active LLM client for image generation",
                    null,
                    ex);
        }

        ExamGenerationLlmClient geminiClient = systemConfigService.findClient("GEMINI");
        if (geminiClient == null) {
            return null;
        }
        return geminiClient;
    }

    private boolean requiresImageGeneration(QuestionPayload question) {
        if (question == null) {
            return false;
        }
        String figureContent = question.getFigureContent();
        if (figureContent == null || figureContent.isBlank()) {
            return false;
        }
        return !isDataUriImage(figureContent);
    }

    private boolean requiresImageGeneration(StimulusPayload stimulus) {
        if (stimulus == null || stimulus.getContent() == null) {
            return false;
        }
        String figureContent = stimulus.getContent().getFigureContent();
        if (figureContent == null || figureContent.isBlank()) {
            return false;
        }
        return !isDataUriImage(figureContent);
    }

    private boolean isDataUriImage(String value) {
        return value != null && value.startsWith("data:image/");
    }

    private String renderTemplate(String template, Map<String, String> params) {
        if (template == null) {
            return "";
        }
        if (params == null || params.isEmpty()) {
            return template;
        }

        StringBuffer sb = new StringBuffer();
        Matcher matcher = Pattern.compile("\\{\\{(\\w+)}}").matcher(template);
        while (matcher.find()) {
            String key = matcher.group(1);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(
                    params.getOrDefault(key, matcher.group(0))));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String resolveLiteraturePlaceholders(String template) {
        if (template == null || template.isBlank()) {
            return template == null ? "" : template;
        }

        Pattern placeholderPattern = Pattern.compile("\\[literature_stimuli_(\\d+)]");
        Matcher matcher = placeholderPattern.matcher(template);
        List<String> orderedPlaceholders = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        while (matcher.find()) {
            String placeholder = matcher.group(0);
            if (seen.add(placeholder)) {
                orderedPlaceholders.add(placeholder);
            }
        }

        if (orderedPlaceholders.isEmpty()) {
            return template;
        }

        List<LiteratureStimuliBank> selected = literatureStimuliBankService.pickRandomStimuli(orderedPlaceholders.size());
        Map<String, String> replacements = new LinkedHashMap<>();
        for (int i = 0; i < orderedPlaceholders.size(); i++) {
            replacements.put(orderedPlaceholders.get(i), formatLiteratureStimulus(selected.get(i)));
        }

        String resolved = template;
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            resolved = resolved.replace(entry.getKey(), entry.getValue());
        }
        return resolved;
    }

    private String formatLiteratureStimulus(LiteratureStimuliBank stimulus) {
        StringBuilder sb = new StringBuilder();
        sb.append("Title: ").append(defaultText(stimulus.getName())).append('\n');
        sb.append("Type: ").append(stimulus.getType()).append('\n');
        if (stimulus.getAuthor() != null) {
            sb.append("Author Pen Name: ").append(defaultText(stimulus.getAuthor().getPenName())).append('\n');
            if (stimulus.getAuthor().getPeriod() != null && !stimulus.getAuthor().getPeriod().isBlank()) {
                sb.append("Period: ").append(stimulus.getAuthor().getPeriod()).append('\n');
            }
        }
        sb.append("Content:\n").append(defaultText(stimulus.getContent())).append('\n');
        if (stimulus.getNotes() != null) {
            try {
                sb.append("Notes:\n").append(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(stimulus.getNotes())).append('\n');
            } catch (Exception ex) {
                lokiLoggerUtil.warn(ExamGenerationService.class,
                        "Failed to pretty-print literature stimulus notes",
                        lokiLoggerUtil.context("stimulusId", stimulus.getId()),
                        ex);
                sb.append("Notes:\n").append(stimulus.getNotes()).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private String defaultText(String value) {
        return value == null ? "" : value;
    }

    private record PromptExecutionResult(int index, ExamResponseDTO dto) {
    }

    private record PromptFailureContext(int promptIndex, int iterationIndex, PromptRequest request) {
    }

    public record GenerationOptions(String examType,
                                    List<String> pricingAttributes,
                                    Integer figure,
                                    Integer table,
                                    boolean allowImageGeneration,
                                    int defaultFigureRatioPercent) {
    }

    private record ResolvedPromptPlan(PromptRequest request,
                                      Integer totalQuestions,
                                      Integer figureCount,
                                      Integer tableCount) {
    }

    private record FigureContentTask(int referenceId,
                                     String rawFigureContent,
                                     Consumer<String> replacer) {
        private void replaceWith(String replacement) {
            replacer.accept(replacement);
        }
    }

    private static final class PromptPlanDraft {
        private final PromptRequest request;
        private final Integer totalQuestions;
        private Integer figureCount;
        private Integer tableCount;

        private PromptPlanDraft(PromptRequest request, Integer totalQuestions, Integer figureCount, Integer tableCount) {
            this.request = request;
            this.totalQuestions = totalQuestions;
            this.figureCount = figureCount;
            this.tableCount = tableCount;
        }

        private PromptRequest request() {
            return request;
        }

        private Integer totalQuestions() {
            return totalQuestions;
        }

        private Integer figureCount() {
            return figureCount;
        }

        private void setFigureCount(Integer figureCount) {
            this.figureCount = figureCount;
        }

        private Integer tableCount() {
            return tableCount;
        }

        private void setTableCount(Integer tableCount) {
            this.tableCount = tableCount;
        }
    }

    private static final class DistributionSlot {
        private final int index;
        private int value;
        private final double remainder;

        private DistributionSlot(int index, int value, double remainder) {
            this.index = index;
            this.value = value;
            this.remainder = remainder;
        }

        private int index() {
            return index;
        }

        private int value() {
            return value;
        }

        private void setValue(int value) {
            this.value = value;
        }

        private double remainder() {
            return remainder;
        }
    }
}
