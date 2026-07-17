package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.BlueprintSectionPromptPlan;
import vn.eduone.examgeneration.entity.ExamGenerationJob;
import vn.eduone.examgeneration.entity.PromptExecutionLog;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.repository.PromptExecutionLogRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PromptExecutionLogService {

    private final PromptExecutionLogRepository promptExecutionLogRepository;
    private final ExamGenerationJobService examGenerationJobService;

    @Transactional(readOnly = true)
    public PromptExecutionLog findById(Long id) {
        return promptExecutionLogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PromptExecutionLog not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<PromptExecutionLog> findByJobId(Long jobId) {
        return promptExecutionLogRepository.findByJobId(jobId);
    }

    @Transactional(readOnly = true)
    public List<PromptExecutionLog> findByJobIdOrdered(Long jobId) {
        return promptExecutionLogRepository.findByJobIdOrderByExecutionOrderAscIterationIndexAsc(jobId);
    }

    @Transactional(readOnly = true)
    public List<PromptExecutionLog> findByJobIdAndStatus(Long jobId, String status) {
        return promptExecutionLogRepository.findByJobIdAndStatus(jobId, status);
    }

    @Transactional
    public PromptExecutionLog createLog(Long jobId, BlueprintSectionPromptPlan plan,
                                        PromptTemplate promptTemplate,
                                        Integer executionOrder, Integer iterationIndex) {
        ExamGenerationJob job = (jobId != null) ? examGenerationJobService.findById(jobId) : null;
        PromptExecutionLog log = PromptExecutionLog.builder()
                .job(job)
                .plan(plan)
                .promptTemplate(promptTemplate)
                .executionOrder(executionOrder)
                .iterationIndex(iterationIndex)
                .status("PENDING")
                .build();
        return promptExecutionLogRepository.save(log);
    }

    @Transactional
    public PromptExecutionLog updateSuccess(Long id, String renderedPrompt, String modelResponse) {
        PromptExecutionLog log = findById(id);
        log.setStatus("SUCCESS");
        log.setRenderedPrompt(renderedPrompt);
        log.setModelResponse(modelResponse);
        log.setErrorMessage(null);
        return promptExecutionLogRepository.save(log);
    }

    @Transactional
    public PromptExecutionLog updateFailed(Long id, String renderedPrompt, String errorMessage) {
        PromptExecutionLog log = findById(id);
        log.setStatus("FAILED");
        log.setRenderedPrompt(renderedPrompt);
        log.setErrorMessage(errorMessage);
        return promptExecutionLogRepository.save(log);
    }

    @Transactional
    public PromptExecutionLog save(PromptExecutionLog log) {
        return promptExecutionLogRepository.save(log);
    }
}
