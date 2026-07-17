package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.PromptUsageLog;
import vn.eduone.examgeneration.repository.PromptUsageLogRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PromptUsageLogService {

    private final PromptUsageLogRepository promptUsageLogRepository;

    @Transactional(readOnly = true)
    public PromptUsageLog findById(Long id) {
        return promptUsageLogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PromptUsageLog not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<PromptUsageLog> findByJobId(Long jobId) {
        return promptUsageLogRepository.findByGenerationJobId(jobId);
    }

    @Transactional(readOnly = true)
    public List<PromptUsageLog> findBySectionCode(String sectionCode) {
        return promptUsageLogRepository.findBySectionCode(sectionCode);
    }

    @Transactional(readOnly = true)
    public List<PromptUsageLog> findByPromptCode(String promptCode) {
        return promptUsageLogRepository.findByPromptCode(promptCode);
    }

    @Transactional(readOnly = true)
    public Long sumTotalTokensByJobId(Long jobId) {
        Long total = promptUsageLogRepository.sumTotalTokensByJobId(jobId);
        return total != null ? total : 0L;
    }

    @Transactional(readOnly = true)
    public BigDecimal sumEstimatedCostByJobId(Long jobId) {
        BigDecimal total = promptUsageLogRepository.sumEstimatedCostByJobId(jobId);
        return total != null ? total : BigDecimal.ZERO;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PromptUsageLog save(PromptUsageLog log) {
        return promptUsageLogRepository.save(log);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        promptUsageLogRepository.deleteById(id);
    }
}
