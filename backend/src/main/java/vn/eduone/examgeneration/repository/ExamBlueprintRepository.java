package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.ExamBlueprint;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamBlueprintRepository extends JpaRepository<ExamBlueprint, Long> {
    Optional<ExamBlueprint> findByCode(String code);
    List<ExamBlueprint> findByActive(Boolean active);
    boolean existsByCode(String code);
}
