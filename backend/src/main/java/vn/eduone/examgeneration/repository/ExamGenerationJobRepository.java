package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.ExamGenerationJob;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExamGenerationJobRepository extends JpaRepository<ExamGenerationJob, Long> {
    Optional<ExamGenerationJob> findByExamCode(String examCode);
    Optional<ExamGenerationJob> findByIdAndUserId(Long id, UUID userId);
    List<ExamGenerationJob> findByStatus(String status);
    List<ExamGenerationJob> findByBlueprintId(Long blueprintId);
    List<ExamGenerationJob> findByBlueprintIdAndStatus(Long blueprintId, String status);
}
