package vn.eduone.examgeneration.gemini;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.types.Candidate;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.GoogleSearch;
import com.google.genai.types.ImageConfig;
import com.google.genai.types.Part;
import com.google.genai.types.Schema;
import com.google.genai.types.Tool;
import com.google.genai.types.Type;
import com.google.genai.types.UrlContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.dto.response.ExamResponseDTO;
import vn.eduone.examgeneration.entity.LiteratureStimuliBank;
import vn.eduone.examgeneration.entity.PromptExecutionLog;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.entity.Question;
import vn.eduone.examgeneration.entity.Stimulus;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload.QuestionPayload;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload.StimulusPayload;
import vn.eduone.examgeneration.gemini.dto.GenerationEvent;
import vn.eduone.examgeneration.gemini.dto.PromptRequest;
import vn.eduone.examgeneration.mapper.GeminiUsageMapper;
import vn.eduone.examgeneration.mapper.object.GeminiUsageContext;
import vn.eduone.examgeneration.service.LiteratureStimuliBankService;
import vn.eduone.examgeneration.service.PromptExecutionLogService;
import vn.eduone.examgeneration.service.PromptTemplateService;
import vn.eduone.examgeneration.service.PromptUsageLogService;
import vn.eduone.examgeneration.service.QuestionService;
import vn.eduone.examgeneration.service.StimulusService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnBean(Client.class)
public class GeminiExamGenerationService {

    private static final String TEXT_MODEL = "gemini-3-flash-preview";
    private static final String IMAGE_MODEL = "gemini-3.1-flash-image-preview";
    private static final int QUESTIONS_PER_ITERATION = 10;
    private static final String TOTAL_QUESTIONS_PARAM = "total_questions";
    private static final String LEGACY_QUESTION_COUNT_PARAM = "question_count";
    private static final int JSON_PREVIEW_LENGTH = 400;

    private final Client geminiClient;
    private final ObjectMapper objectMapper;
    private final PromptTemplateService promptTemplateService;
    private final PromptExecutionLogService promptExecutionLogService;
    private final PromptUsageLogService promptUsageLogService;
    private final StimulusService stimulusService;
    private final QuestionService questionService;
    private final LiteratureStimuliBankService literatureStimuliBankService;

    @Transactional
    public List<ExamResponseDTO> generateExam(Long jobId, List<PromptRequest> requests) {
        return generateExam(jobId, requests, true, event -> {
        });
    }

    @Transactional
    public List<ExamResponseDTO> generateExam(Long jobId, List<PromptRequest> requests,
                                              Boolean includeDetailedSolutions) {
        return generateExam(jobId, requests, includeDetailedSolutions, event -> {
        });
    }

    @Transactional
    public List<ExamResponseDTO> generateExam(Long jobId, List<PromptRequest> requests,
                                              Boolean includeDetailedSolutions,
                                              Consumer<GenerationEvent> onEvent) {
        List<PromptRequest> expandedRequests = expandRequestsByTotalQuestions(requests);
        List<ExamResponseDTO> results = new ArrayList<>();
        Map<Long, Integer> iterationCounter = new HashMap<>();
        int total = expandedRequests.size();

        onEvent.accept(GenerationEvent.started(total));

        for (int i = 0; i < expandedRequests.size(); i++) {
            PromptRequest request = expandedRequests.get(i);
            int iterationIndex = iterationCounter.merge(request.getPromptTemplateId(), 1, Integer::sum);

            try {
                ExamResponseDTO dto = executeOnePrompt(jobId, request, iterationIndex, i, total,
                        Boolean.TRUE.equals(includeDetailedSolutions), onEvent);
                results.add(dto);
            } catch (RuntimeException ex) {
                onEvent.accept(GenerationEvent.error(i, total,
                        "Prompt " + (i + 1) + " failed: " + ex.getMessage()));
                throw ex;
            }
        }

        onEvent.accept(GenerationEvent.completed(total, results));
        return results;
    }

    private ExamResponseDTO executeOnePrompt(Long jobId, PromptRequest request, int iterationIndex,
                                             int index, int total,
                                             boolean includeDetailedSolutions,
                                             Consumer<GenerationEvent> onEvent) {
        onEvent.accept(GenerationEvent.promptStarted(index, total,
                request.getPromptTemplateId(), iterationIndex));

        PromptTemplate template = promptTemplateService.findById(request.getPromptTemplateId());
        String renderedSystemPrompt = resolveLiteraturePlaceholders(template.getSystemPrompt());

        PromptExecutionLog execLog = promptExecutionLogService.createLog(
                jobId, null, template, iterationIndex, iterationIndex);

        GenerateContentResponse response;
        GeminiExamPayload payload;
        String renderedUserPrompt = renderResolvedUserPrompt(template, request.getParams());
        String rawJson;

        try {
            response = callTextModel(renderedSystemPrompt, template, renderedUserPrompt, includeDetailedSolutions);
            rawJson = sanitizeJson(stripJsonFences(extractText(response)));
            payload = parsePayload(rawJson);
            promptExecutionLogService.updateSuccess(execLog.getId(), renderedUserPrompt, rawJson);
        } catch (Exception ex) {
            log.error("Gemini text generation failed for templateId={} iteration={}",
                    request.getPromptTemplateId(), iterationIndex, ex);
            promptExecutionLogService.updateFailed(execLog.getId(), buildPromptLogPreview(template, request), ex.getMessage());
            saveUsageLog(jobId, execLog.getId(), request, template, iterationIndex, null, "FAILED");
            throw new RuntimeException("Gemini generation failed: " + ex.getMessage(), ex);
        }

        saveUsageLog(jobId, execLog.getId(), request, template, iterationIndex, response, "SUCCESS");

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

    private GenerateContentResponse callTextModel(String systemPrompt, PromptTemplate template, String userPrompt,
                                                  boolean includeDetailedSolutions) {
        GenerateContentConfig.Builder config = GenerateContentConfig.builder()
                .systemInstruction(Content.builder()
                        .role("system")
                        .parts(Part.fromText(systemPrompt != null ? systemPrompt : ""))
                        .build())
                .responseMimeType("application/json")
                .responseSchema(buildExamResponseSchema());

        List<Tool> tools = new ArrayList<>();
        if (Boolean.TRUE.equals(template.getUseGoogleSearch())) {
            tools.add(Tool.builder().googleSearch(GoogleSearch.builder().build()).build());
        }
        if (Boolean.TRUE.equals(template.getUseUrlContext())) {
            tools.add(Tool.builder().urlContext(UrlContext.builder().build()).build());
        }
        if (!tools.isEmpty()) {
            config.tools(tools);
        }

        try {
            return geminiClient.models.generateContent(TEXT_MODEL, userPrompt, config.build());
        } catch (Exception e) {
            throw new RuntimeException("Gemini text model call failed: " + e.getMessage(), e);
        }
    }

    private String renderResolvedUserPrompt(PromptTemplate template, Map<String, String> params) {
        return resolveLiteraturePlaceholders(renderTemplate(template.getUserPromptTemplate(), params));
    }

    private GeminiExamPayload parsePayload(String rawJson) {
        try {
            return objectMapper.readValue(rawJson, GeminiExamPayload.class);
        } catch (JsonProcessingException ex) {
            String preview = rawJson == null ? "" : rawJson.substring(0, Math.min(rawJson.length(), JSON_PREVIEW_LENGTH));
            throw new RuntimeException("Gemini returned incomplete or invalid JSON: "
                    + ex.getOriginalMessage() + ". Preview: " + preview, ex);
        }
    }

    private String buildPromptLogPreview(PromptTemplate template, PromptRequest request) {
        try {
            return renderResolvedUserPrompt(template, request.getParams());
        } catch (Exception ex) {
            return "[prompt preview unavailable] " + ex.getMessage();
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

    private List<PromptRequest> expandRequestsByTotalQuestions(List<PromptRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<PromptRequest> expanded = new ArrayList<>();
        for (PromptRequest request : requests) {
            if (request == null) {
                continue;
            }

            Integer totalQuestions = extractTotalQuestions(request);
            if (totalQuestions == null || totalQuestions <= QUESTIONS_PER_ITERATION) {
                expanded.add(copyRequest(request, request.getParams()));
                continue;
            }

            for (Integer splitCount : splitQuestionCounts(totalQuestions)) {
                expanded.add(copyRequest(request, withSplitQuestionCount(request.getParams(), splitCount)));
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
                .params(params != null ? new HashMap<>(params) : new HashMap<>())
                .build();
    }

    private Map<String, String> withSplitQuestionCount(Map<String, String> params, int splitQuestionCount) {
        Map<String, String> batchParams = new HashMap<>();
        if (params != null) {
            batchParams.putAll(params);
        }
        String splitValue = String.valueOf(splitQuestionCount);
        batchParams.put(TOTAL_QUESTIONS_PARAM, splitValue);
        batchParams.put(LEGACY_QUESTION_COUNT_PARAM, splitValue);
        return batchParams;
    }

    private Schema buildExamResponseSchema() {
        Schema stringSchema = Schema.builder().type(Type.Known.STRING).build();
        Schema intSchema = Schema.builder().type(Type.Known.INTEGER).build();
        Schema intNullableSchema = Schema.builder().type(Type.Known.INTEGER).nullable(true).build();
        Schema stringNullableSchema = Schema.builder().type(Type.Known.STRING).nullable(true).build();
        Schema stringListSchema = Schema.builder().type(Type.Known.ARRAY).items(stringSchema).build();

        Schema optionSchema = Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(Map.of(
                        "option_id", stringNullableSchema,
                        "label", stringNullableSchema,
                        "text", stringNullableSchema
                ))
                .build();

        Schema answerSchema = Schema.builder()
                .type(Type.Known.OBJECT)
                .nullable(true)
                .properties(Map.of(
                        "answer_type", stringNullableSchema,
                        "correct_option_id", stringNullableSchema,
                        "accepted_answers", stringListSchema,
                        "display_answer", stringNullableSchema
                ))
                .build();

        Schema solutionSchema = Schema.builder()
                .type(Type.Known.OBJECT)
                .nullable(true)
                .properties(Map.of(
                        "explanation", stringNullableSchema,
                        "final_answer_text", stringNullableSchema
                ))
                .build();

        Schema metadataSchema = Schema.builder()
                .type(Type.Known.OBJECT)
                .nullable(true)
                .properties(Map.of(
                        "exam_section_id", intNullableSchema,
                        "grade", intNullableSchema,
                        "chapter", stringNullableSchema,
                        "difficulty_level", intNullableSchema,
                        "assessment_target", stringListSchema,
                        "tags", stringListSchema
                ))
                .build();

        Schema questionSchema = Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(Map.ofEntries(
                        Map.entry("id", intNullableSchema),
                        Map.entry("subject", stringNullableSchema),
                        Map.entry("question_type", stringNullableSchema),
                        Map.entry("stimulus_id", stringNullableSchema),
                        Map.entry("content", stringNullableSchema),
                        Map.entry("figure_content", stringNullableSchema),
                        Map.entry("table_content", stringNullableSchema),
                        Map.entry("options", Schema.builder().type(Type.Known.ARRAY).items(optionSchema).build()),
                        Map.entry("answer", answerSchema),
                        Map.entry("solution", solutionSchema),
                        Map.entry("metadata", metadataSchema)
                ))
                .build();

        Schema stimulusContentSchema = Schema.builder()
                .type(Type.Known.OBJECT)
                .nullable(true)
                .properties(Map.of(
                        "text", stringNullableSchema,
                        "table_content", stringNullableSchema,
                        "figure_content", stringNullableSchema,
                        "source_text", stringNullableSchema,
                        "source_url", stringNullableSchema
                ))
                .build();

        Schema stimulusSchema = Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(Map.of(
                        "id", stringNullableSchema,
                        "subject", stringNullableSchema,
                        "title", stringNullableSchema,
                        "shared_for_questions", stringListSchema,
                        "content", stimulusContentSchema
                ))
                .build();

        return Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(Map.of(
                        "stimuli", Schema.builder().type(Type.Known.ARRAY).items(stimulusSchema).build(),
                        "questions", Schema.builder().type(Type.Known.ARRAY).items(questionSchema).build()
                ))
                .build();
    }

    private void generateImagesForPayload(GeminiExamPayload payload,
                                          int promptIndex, int promptTotal,
                                          Consumer<GenerationEvent> onEvent) {
        if (payload == null) {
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
                task.replaceWith(generateImage(task.rawFigureContent()));
                onEvent.accept(GenerationEvent.imageDone(
                        promptIndex, promptTotal, task.referenceId(), imageCurrent, imageTotal));
            } catch (Exception ex) {
                log.warn("Image generation failed for figure reference id={}, keeping description. Error: {}",
                        task.referenceId(), ex.getMessage());
                onEvent.accept(GenerationEvent.error(promptIndex, promptTotal,
                        "Image generation failed for figure reference id=" + task.referenceId() + ": " + ex.getMessage()));
            }
        }
    }

    private List<FigureContentTask> collectFigureContentTasks(GeminiExamPayload payload) {
        List<FigureContentTask> tasks = new ArrayList<>();

        if (payload.getStimuli() != null) {
            for (StimulusPayload stimulus : payload.getStimuli()) {
                if (stimulus != null
                        && stimulus.getContent() != null
                        && stimulus.getContent().getFigureContent() != null
                        && !stimulus.getContent().getFigureContent().isBlank()) {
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
                if (question != null && question.getFigureContent() != null && !question.getFigureContent().isBlank()) {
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

    private String generateImage(String description) {
        String imagePrompt = """
        Vẽ hình ảnh dựa trên mô tả như sau:\n
        """ + description + """
        \nHình ảnh phải rõ ràng, chính xác về mặt khoa học. Không tạo ảnh quá phức tạp, nên theo phong cách đồ hoạ phẳng, hình hoạ kỹ thuật. Màu sắc là dạng grayscale (đen trắng). Các số và chữ cái trong ảnh theo kiểu latex. Nội dung hình ảnh tuân theo đúng mô tả, không thêm bất kỳ văn bản nào khác.""";
        GenerateContentConfig config = GenerateContentConfig.builder()
                .responseModalities(List.of("IMAGE"))
                .imageConfig(ImageConfig.builder()
                        .aspectRatio("1:1")
                        .imageSize("512")
                        .build())
                .build();

        GenerateContentResponse response;
        try {
            response = geminiClient.models.generateContent(IMAGE_MODEL, imagePrompt, config);
        } catch (Exception e) {
            throw new RuntimeException("Gemini image model call failed: " + e.getMessage(), e);
        }

        return extractImageAsDataUri(response)
                .orElseThrow(() -> new RuntimeException("No image returned from image model"));
    }

    private Optional<String> extractImageAsDataUri(GenerateContentResponse response) {
        return response.candidates()
                .orElse(List.of())
                .stream()
                .findFirst()
                .flatMap(Candidate::content)
                .flatMap(Content::parts)
                .orElse(List.of())
                .stream()
                .filter(part -> part.inlineData().isPresent())
                .findFirst()
                .flatMap(Part::inlineData)
                .flatMap(blob -> blob.data()
                        .map(bytes -> {
                            String mimeType = blob.mimeType().orElse("image/png");
                            return "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(bytes);
                        }));
    }

    private void persistEntities(GeminiExamPayload payload) {
        Map<String, Stimulus> savedStimuli = new HashMap<>();
        if (payload.getStimuli() != null) {
            for (StimulusPayload sp : payload.getStimuli()) {
                try {
                    Stimulus saved = stimulusService.save(ExamGenerationMapper.toStimulusEntity(sp));
                    savedStimuli.put(sp.getId(), saved);
                } catch (Exception ex) {
                    log.error("Could not persist stimulus geminiId={}: {}", sp.getId(), ex.getMessage());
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
                    log.error("Could not persist question geminiId={}: {}", qp.getId(), ex.getMessage());
                }
            }
        }
    }

    private void saveUsageLog(Long jobId, Long execLogId, PromptRequest request,
                              PromptTemplate template, int iterationIndex,
                              GenerateContentResponse response, String status) {
        try {
            GeminiUsageContext context = GeminiUsageContext.builder()
                    .generationJobId(jobId)
                    .promptExecutionLogId(execLogId)
                    .sectionCode(request.getSectionCode() != null ? request.getSectionCode() : "DEFAULT")
                    .promptCode(template.getCode())
                    .iterationIndex(iterationIndex)
                    .modelName(TEXT_MODEL)
                    .inputImageCount(0)
                    .outputImageCount(0)
                    .status(status)
                    .createdAt(LocalDateTime.now())
                    .build();
            promptUsageLogService.save(GeminiUsageMapper.toPromptUsageLog(response, context));
        } catch (Exception ex) {
            log.warn("Failed to persist usage log: {}", ex.getMessage());
        }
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
                sb.append("Notes:\n").append(stimulus.getNotes()).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private String defaultText(String value) {
        return value == null ? "" : value;
    }

    private String extractText(GenerateContentResponse response) {
        return response.candidates()
                .orElse(List.of())
                .stream()
                .findFirst()
                .flatMap(Candidate::content)
                .flatMap(Content::parts)
                .orElse(List.of())
                .stream()
                .filter(p -> p.text().isPresent())
                .findFirst()
                .flatMap(Part::text)
                .orElseThrow(() -> new RuntimeException("No text content in Gemini response"));
    }

    private String stripJsonFences(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();

        if (s.startsWith("```")) {
            s = s.replaceFirst("^```[a-zA-Z]*\\s*", "");
            s = s.replaceFirst("\\s*```$", "");
            s = s.trim();
        }

        if (!s.isEmpty() && s.charAt(0) != '{' && s.charAt(0) != '[') {
            int start = -1;
            for (int i = 0; i < s.length(); i++) {
                char ch = s.charAt(i);
                if (ch == '{' || ch == '[') {
                    start = i;
                    break;
                }
            }
            if (start != -1) {
                s = s.substring(start).trim();
            }
        }

        if (!s.isEmpty()) {
            char open = s.charAt(0);
            char close = open == '{' ? '}' : open == '[' ? ']' : 0;
            if (close != 0) {
                int end = s.lastIndexOf(close);
                if (end != -1) {
                    s = s.substring(0, end + 1);
                }
            }
        }

        return s.trim();
    }

    private String sanitizeJson(String json) {
        if (json == null || json.isBlank()) {
            return json;
        }
        StringBuilder sb = new StringBuilder(json.length() + 16);
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\') {
                char next = i + 1 < json.length() ? json.charAt(i + 1) : 0;
                if (next == '"' || next == '\\' || next == '/'
                        || next == 'b' || next == 'f' || next == 'n'
                        || next == 'r' || next == 't' || next == 'u') {
                    sb.append(c);
                    sb.append(next);
                    i++;
                } else {
                    sb.append('\\');
                    sb.append('\\');
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private record FigureContentTask(int referenceId,
                                     String rawFigureContent,
                                     java.util.function.Consumer<String> replacer) {
        private void replaceWith(String replacement) {
            replacer.accept(replacement);
        }
    }
}
