package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.PromptExecutionLog;

import java.util.List;

@Repository
public interface PromptExecutionLogRepository extends JpaRepository<PromptExecutionLog, Long> {
    List<PromptExecutionLog> findByJobId(Long jobId);
    List<PromptExecutionLog> findByJobIdOrderByExecutionOrderAscIterationIndexAsc(Long jobId);
    List<PromptExecutionLog> findByJobIdAndStatus(Long jobId, String status);
    List<PromptExecutionLog> findByStatus(String status);
}
