package vn.eduone.examgeneration.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.examgeneration.entity.ExamGenerationJob;
import vn.eduone.examgeneration.gemini.dto.GenerationEvent;
import vn.eduone.examgeneration.repository.ExamGenerationJobRepository;

import java.util.UUID;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExamGenerationJobService {

    private final ExamGenerationJobRepository examGenerationJobRepository;
    private final ObjectMapper objectMapper;
    private final UserLeafService userLeafService;
    private final LokiLoggerUtil lokiLoggerUtil;

    @Transactional(readOnly = true)
    public ExamGenerationJob findById(Long id) {
        return examGenerationJobRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ExamGenerationJob not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public ExamGenerationJob findByIdAndUserId(Long id, UUID userId) {
        return examGenerationJobRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new RuntimeException("ExamGenerationJob not found with id: " + id));
    }

    @Transactional
    public ExamGenerationJob createAsyncJob(UUID userId,
                                            String examName,
                                            String examType,
                                            String examSubType,
                                            Integer requiredLeaves) {
        ExamGenerationJob job = ExamGenerationJob.builder()
                .userId(userId)
                .examName(examName)
                .examType(examType)
                .examSubType(examSubType)
                .requiredLeaves(requiredLeaves)
                .status("PENDING")
                .build();
        return examGenerationJobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ExamGenerationJob updateProgress(Long id, GenerationEvent event) {
        ExamGenerationJob job = findById(id);
        job.setStatus(isTerminalSuccess(event) ? "SUCCESS" : isTerminalFailure(event) ? "FAILED" : "RUNNING");
        job.setLastEventJson(serializeEvent(event));
        if (isTerminalFailure(event)) {
            job.setErrorMessage(event.getMessage());
            job.setCompletedAt(java.time.LocalDateTime.now());
        }
        return examGenerationJobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ExamGenerationJob markSuccess(Long id, Long generatedExamId, GenerationEvent event) {
        ExamGenerationJob job = findById(id);
        job.setStatus("SUCCESS");
        job.setGeneratedExamId(generatedExamId);
        job.setErrorMessage(null);
        job.setLastEventJson(serializeEvent(event));
        job.setCompletedAt(java.time.LocalDateTime.now());
        return examGenerationJobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ExamGenerationJob markFailed(Long id, String errorMessage, GenerationEvent event) {
        ExamGenerationJob job = findById(id);
        job.setStatus("FAILED");
        job.setErrorMessage(errorMessage);
        job.setLastEventJson(serializeEvent(event));
        job.setCompletedAt(java.time.LocalDateTime.now());
        refundLeavesIfNeeded(job);
        return examGenerationJobRepository.save(job);
    }

    @Transactional(readOnly = true)
    public GenerationEvent readLastEvent(ExamGenerationJob job) {
        if (job.getLastEventJson() == null || job.getLastEventJson().isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(job.getLastEventJson(), GenerationEvent.class);
        } catch (Exception ex) {
            lokiLoggerUtil.error(ExamGenerationJobService.class,
                    "Could not deserialize last job event",
                    lokiLoggerUtil.context("jobId", job.getId()),
                    ex);
            throw new RuntimeException("Could not deserialize last job event for job id: " + job.getId(), ex);
        }
    }

    private String serializeEvent(GenerationEvent event) {
        if (event == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(event);
        } catch (Exception ex) {
            lokiLoggerUtil.error(ExamGenerationJobService.class,
                    "Could not serialize exam generation job event",
                    lokiLoggerUtil.context("eventType", event != null ? event.getType() : null),
                    ex);
            throw new RuntimeException("Could not serialize job event", ex);
        }
    }

    private boolean isTerminalSuccess(GenerationEvent event) {
        return event != null && event.getType() == GenerationEvent.Type.SAVED;
    }

    private boolean isTerminalFailure(GenerationEvent event) {
        return event != null && event.getType() == GenerationEvent.Type.ERROR
                && event.getIndex() == null && event.getTotal() == null;
    }

    private void refundLeavesIfNeeded(ExamGenerationJob job) {
        if (job == null || Boolean.TRUE.equals(job.getLeavesRefunded())) {
            return;
        }
        if (job.getUserId() == null || job.getRequiredLeaves() == null || job.getRequiredLeaves() <= 0) {
            return;
        }
        userLeafService.topUp(
                job.getUserId(),
                job.getRequiredLeaves(),
                "Refund for failed exam generation job #" + job.getId());
        job.setLeavesRefunded(true);
    }
}
