package vn.eduone.lesson.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.eduone.lesson.entity.SectionQuestion;

import java.util.List;
import java.util.UUID;

public interface SectionQuestionRepository extends JpaRepository<SectionQuestion, UUID> {

    List<SectionQuestion> findBySectionIdOrderByOrderIndexAsc(UUID sectionId);

    /** Batch load questions for many sections at once (avoids N+1 on section lists). */
    List<SectionQuestion> findBySectionIdInOrderByOrderIndexAsc(List<UUID> sectionIds);

    void deleteBySectionId(UUID sectionId);
}
