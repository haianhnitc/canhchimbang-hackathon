package vn.eduone.lesson.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.eduone.lesson.entity.SectionQuestion;

import java.util.List;
import java.util.UUID;

public interface SectionQuestionRepository extends JpaRepository<SectionQuestion, UUID> {

    List<SectionQuestion> findBySectionIdOrderByOrderIndexAsc(UUID sectionId);

    void deleteBySectionId(UUID sectionId);
}
