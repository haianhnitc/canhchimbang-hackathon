package vn.eduone.examgeneration.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.eduone.examgeneration.entity.ExamSection;

import java.util.Optional;

@Repository
public interface ExamSectionRepository extends JpaRepository<ExamSection, Long> {
    Optional<ExamSection> findByCode(String code);
    boolean existsByCode(String code);
}
