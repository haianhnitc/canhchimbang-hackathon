package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.PromptUsageLog;

import java.util.List;

@Repository
public interface PromptUsageLogRepository extends JpaRepository<PromptUsageLog, Long> {
    List<PromptUsageLog> findByGenerationJobId(Long generationJobId);
    List<PromptUsageLog> findBySectionCode(String sectionCode);
    List<PromptUsageLog> findByPromptCode(String promptCode);
    List<PromptUsageLog> findByStatus(String status);

    @Query("SELECT SUM(p.totalTokens) FROM PromptUsageLog p WHERE p.generationJobId = :jobId")
    Long sumTotalTokensByJobId(@Param("jobId") Long jobId);

    @Query("SELECT SUM(p.estimatedCost) FROM PromptUsageLog p WHERE p.generationJobId = :jobId")
    java.math.BigDecimal sumEstimatedCostByJobId(@Param("jobId") Long jobId);
}
