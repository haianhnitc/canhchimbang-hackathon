package vn.eduone.lesson.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.eduone.lesson.entity.Section;

import java.util.List;
import java.util.UUID;

public interface SectionRepository extends JpaRepository<Section, UUID> {

    List<Section> findByLessonIdOrderByOrderIndexAsc(UUID lessonId);

    void deleteByLessonId(UUID lessonId);
}
