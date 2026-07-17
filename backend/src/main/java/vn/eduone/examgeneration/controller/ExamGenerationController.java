package vn.eduone.examgeneration.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.eduone.auth.config.CustomUserDetails;
import vn.eduone.examgeneration.dto.request.CreateGeneratedExamEditHistoryRequestDTO;
import vn.eduone.examgeneration.dto.request.UpdateGeneratedExamAccessRequestDTO;
import vn.eduone.examgeneration.dto.request.UpdateGeneratedExamQuestionRequestDTO;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.logging.RequestIdContext;
import vn.eduone.examgeneration.dto.response.ExamResponseDTO;
import vn.eduone.examgeneration.dto.response.GeneratedExamAccessPermissionResponseDTO;
import vn.eduone.examgeneration.dto.response.GeneratedExamEditHistoryResponseDTO;
import vn.eduone.examgeneration.dto.response.GeneratedExamHistoryItemDTO;
import vn.eduone.examgeneration.dto.response.QuestionResponseDTO;
import vn.eduone.examgeneration.entity.ExamGenerationJob;
import vn.eduone.examgeneration.entity.GeneratedExam;
import vn.eduone.examgeneration.gemini.dto.GenerationEvent;
import vn.eduone.examgeneration.gemini.dto.PromptRequest;
import vn.eduone.examgeneration.service.ExamGenerationService;
import vn.eduone.examgeneration.service.ExamGenerationJobService;
import vn.eduone.examgeneration.service.GeneratedExamService;
import vn.eduone.examgeneration.service.InsufficientLeavesException;
import vn.eduone.examgeneration.service.LeafCustomFeatureService;
import vn.eduone.examgeneration.service.PromptTemplateService;
import vn.eduone.examgeneration.service.UserLeafService;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/exam-generation")
@RequiredArgsConstructor
public class ExamGenerationController {
    private final ExamGenerationService generationService;
    private final ExamGenerationJobService examGenerationJobService;
    private final UserLeafService userLeafService;
    private final GeneratedExamService generatedExamService;
    private final LeafCustomFeatureService leafCustomFeatureService;
    private final PromptTemplateService promptTemplateService;
    private final LokiLoggerUtil lokiLoggerUtil;

    // ─── Blocking endpoint ────────────────────────────────────────────────────

    /**
     * POST /api/v1/exam-generation/generate
     *
     * Synchronous generation. Checks and deducts leaf cost before starting.
     * Returns HTTP 402 if the user has insufficient leaves.
     */
    @PostMapping("/generate")
    public ResponseEntity<?> generate(
            @RequestBody GenerateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        UUID userId = userDetails.getUser().getId();
        int requiredLeaves = calculateRequiredLeaves(request);
        String reason = "Exam generation — " + request.getPrompts().size() + " prompt(s), " + requiredLeaves + " leaf cost";
        ExamGenerationService.GenerationOptions generationOptions = generationService.buildOptions(
                request.getExamType(),
                request.getPricingAttributes(),
                request.getFigure(),
                request.getTable());

        try {
            userLeafService.checkAndDeduct(userId, requiredLeaves, reason);
        } catch (InsufficientLeavesException ex) {
            lokiLoggerUtil.warn(ExamGenerationController.class,
                    "Insufficient leaves for synchronous exam generation",
                    lokiLoggerUtil.context("userId", userId, "requiredLeaves", requiredLeaves, "reason", reason),
                    ex);
            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED)
                    .body(new LeafErrorResponse(ex.getAvailable(), ex.getRequired(), ex.getMessage()));
        }

        List<ExamResponseDTO> results = generationService.generateExam(
                request.getJobId(),
                request.getPrompts(),
                request.getIsGenerateDetailedSolution(),
                generationOptions);
        GeneratedExam savedExam = generatedExamService.save(
                userId,
                request.getJobId(),
                request.getExamName(),
                requiredLeaves,
                request.getExamType(),
                request.getExamSubType(),
                request.getIsGenerateDetailedSolution(),
                generationService.hasAnyFigureRequest(request.getPrompts(), generationOptions),
                results);

        return ResponseEntity.ok()
                .header("X-Generated-Exam-Id", savedExam.getId().toString())
                .body(results);
    }

    @PostMapping("/generate/jobs")
    public ResponseEntity<?> generateAsync(
            @RequestBody GenerateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        UUID userId = userDetails.getUser().getId();
        int requiredLeaves = calculateRequiredLeaves(request);
        String reason = "Exam generation (async) — " + request.getPrompts().size() + " prompt(s), " + requiredLeaves + " leaf cost";
        ExamGenerationService.GenerationOptions generationOptions = generationService.buildOptions(
                request.getExamType(),
                request.getPricingAttributes(),
                request.getFigure(),
                request.getTable());

        try {
            userLeafService.checkAndDeduct(userId, requiredLeaves, reason);
        } catch (InsufficientLeavesException ex) {
            lokiLoggerUtil.warn(ExamGenerationController.class,
                    "Insufficient leaves for async exam generation",
                    lokiLoggerUtil.context("userId", userId, "requiredLeaves", requiredLeaves, "reason", reason),
                    ex);
            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED)
                    .body(new LeafErrorResponse(ex.getAvailable(), ex.getRequired(), ex.getMessage()));
        }

        ExamGenerationJob job = examGenerationJobService.createAsyncJob(
                userId,
                request.getExamName(),
                request.getExamType(),
                request.getExamSubType(),
                requiredLeaves);
        String requestId = RequestIdContext.get();

        Thread.ofVirtual()
                .name("async-gen-" + userId + "-" + job.getId())
                .start(RequestIdContext.wrap(requestId,
                        () -> runGenerationJob(job.getId(), request, generationOptions, userId, requiredLeaves)));

        return ResponseEntity.accepted().body(new JobSubmissionResponse(job.getId(), job.getStatus()));
    }

    @GetMapping("/generate/jobs/{jobId}/status")
    public ResponseEntity<JobStatusResponse> getJobStatus(
            @PathVariable Long jobId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        UUID userId = userDetails.getUser().getId();
        ExamGenerationJob job = examGenerationJobService.findByIdAndUserId(jobId, userId);
        GenerationEvent event = examGenerationJobService.readLastEvent(job);

        return ResponseEntity.ok(JobStatusResponse.builder()
                .jobId(job.getId())
                .code(job.getStatus())
                .event(event)
                .generatedExamId(job.getGeneratedExamId())
                .errorMessage(job.getErrorMessage())
                .build());
    }

    private void runGenerationJob(Long jobId,
                                  GenerateRequest request,
                                  ExamGenerationService.GenerationOptions generationOptions,
                                  UUID userId,
                                  int requiredLeaves) {
        try {
            List<ExamResponseDTO> results = generationService.generateExam(
                    jobId,
                    request.getPrompts(),
                    request.getIsGenerateDetailedSolution(),
                    generationOptions,
                    event -> examGenerationJobService.updateProgress(jobId, event));

            GeneratedExam savedExam = generatedExamService.save(
                    userId,
                    jobId,
                    request.getExamName(),
                    requiredLeaves,
                    request.getExamType(),
                    request.getExamSubType(),
                    request.getIsGenerateDetailedSolution(),
                    generationService.hasAnyFigureRequest(request.getPrompts(), generationOptions),
                    results);

            examGenerationJobService.markSuccess(
                    jobId,
                    savedExam.getId(),
                    GenerationEvent.saved(savedExam.getId()));
        } catch (Exception ex) {
            log.error("Fatal error during async generation job {}", jobId, ex);
            lokiLoggerUtil.error(ExamGenerationController.class,
                    "Fatal error during async exam generation job",
                    lokiLoggerUtil.context("jobId", jobId, "userId", userId, "requiredLeaves", requiredLeaves),
                    ex);
            GenerationEvent fatal = GenerationEvent.error(null, null,
                    "Fatal error: " + ex.getMessage());
            examGenerationJobService.markFailed(jobId, fatal.getMessage(), fatal);
        }
    }

    private int calculateRequiredLeaves(GenerateRequest request) {
        int promptLeaves = promptTemplateService.calculateLeafCost(request.getPrompts());
        int pricingAttributeLeaves = leafCustomFeatureService.calculateAmountForCodes(request.getPricingAttributes());
        return promptLeaves + pricingAttributeLeaves;
    }

    // ─── Request / response bodies ────────────────────────────────────────────

    @GetMapping("/generated-exams/{examId}/content")
    public ResponseEntity<List<ExamResponseDTO>> getGeneratedExamContent(
            @PathVariable Long examId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                generatedExamService.getGeneratedContent(examId, userDetails.getUser().getId()));
    }

    @GetMapping("/generated-exams/{examId}/content/all")
    public ResponseEntity<List<ExamResponseDTO>> getGeneratedExamContentAllUsers(
            @PathVariable Long examId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                generatedExamService.getGeneratedContent(examId, userDetails.getUser().getId()));
    }

    @GetMapping("/generated-exams/{examId}/access-permission")
    public ResponseEntity<GeneratedExamAccessPermissionResponseDTO> getGeneratedExamAccessPermission(
            @PathVariable Long examId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                generatedExamService.getAccessPermission(examId, userDetails.getUser().getId()));
    }

    @PutMapping("/generated-exams/{examId}/access-permission")
    public ResponseEntity<GeneratedExamAccessPermissionResponseDTO> updateGeneratedExamAccessPermission(
            @PathVariable Long examId,
            @Valid @RequestBody UpdateGeneratedExamAccessRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                generatedExamService.updateAccessPermission(examId, userDetails.getUser().getId(), request));
    }

    @GetMapping("/generated-exams/history")
    public ResponseEntity<List<GeneratedExamHistoryItemDTO>> getGeneratedExamHistory(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                generatedExamService.getHistory(userDetails.getUser().getId()));
    }

    @GetMapping("/generated-exams/history/all")
    public ResponseEntity<List<GeneratedExamHistoryItemDTO>> getGeneratedExamHistoryAllUsers() {
        return ResponseEntity.ok(generatedExamService.getHistoryAll());
    }

    @PostMapping("/generated-exams/{examId}/edit-history")
    public ResponseEntity<GeneratedExamEditHistoryResponseDTO> createGeneratedExamEditHistory(
            @PathVariable Long examId,
            @Valid @RequestBody CreateGeneratedExamEditHistoryRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                generatedExamService.createEditHistory(examId, userDetails.getUser().getId(), request));
    }

    @GetMapping("/generated-exams/{examId}/edit-history")
    public ResponseEntity<List<GeneratedExamEditHistoryResponseDTO>> getGeneratedExamEditHistory(
            @PathVariable Long examId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(
                generatedExamService.getEditHistory(examId, userDetails.getUser().getId()));
    }

    @PostMapping("/generated-exams/{examId}/questions/replace")
    public ResponseEntity<Void> replaceGeneratedExamQuestion(
            @PathVariable Long examId,
            @RequestBody ReplaceQuestionRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        generatedExamService.replaceQuestion(
                examId,
                userDetails.getUser().getId(),
                request.getOldQuestionId(),
                request.getReplacementQuestion());
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/generated-exams/{examId}/questions/{questionId}")
    public ResponseEntity<QuestionResponseDTO> updateGeneratedExamQuestion(
            @PathVariable Long examId,
            @PathVariable Integer questionId,
            @RequestBody UpdateGeneratedExamQuestionRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(generatedExamService.updateQuestion(
                examId,
                userDetails.getUser().getId(),
                questionId,
                request));
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class GenerateRequest {
        private String examName;

        private String examType;

        private String examSubType;

        /** Optional parent ExamGenerationJob ID; may be null. */
        private Long jobId;

        /** Ordered list of prompts to execute. May include duplicates for repeats. */
        private List<PromptRequest> prompts;

        /** Optional leaf pricing add-ons by LeafCustomFeature.code. */
        private List<String> pricingAttributes = new ArrayList<>();

        /** Optional total figure count for the request. */
        private Integer figure;

        /** Optional total table count for the request. */
        private Integer table;

        /** Whether response should include detailed explanation in solution. */
        private Boolean isGenerateDetailedSolution = Boolean.TRUE;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class JobStatusResponse {
        private Long jobId;
        private String code;
        private GenerationEvent event;
        private Long generatedExamId;
        private String errorMessage;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class JobSubmissionResponse {
        private Long jobId;
        private String code;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class LeafErrorResponse {
        private int availableLeaves;
        private int requiredLeaves;
        private String message;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ReplaceQuestionRequest {
        private Integer oldQuestionId;
        private QuestionResponseDTO replacementQuestion;
    }
}
