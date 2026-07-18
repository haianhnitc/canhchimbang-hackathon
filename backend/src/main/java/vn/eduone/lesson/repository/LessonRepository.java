package vn.eduone.lesson.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.eduone.lesson.entity.Lesson;

import java.util.List;
import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {

    List<Lesson> findByCourseIdOrderByOrderIndexAsc(UUID courseId);

    List<Lesson> findAllByOrderByOrderIndexAsc();
}
