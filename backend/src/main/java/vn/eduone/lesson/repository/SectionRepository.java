package vn.eduone.lesson.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.eduone.lesson.entity.Section;

import java.util.List;
import java.util.UUID;

public interface SectionRepository extends JpaRepository<Section, UUID> {

    List<Section> findByLessonIdOrderByOrderIndexAsc(UUID lessonId);

    /** Batch load sections for many lessons at once (avoids N+1 on the lessons list). */
    List<Section> findByLessonIdInOrderByOrderIndexAsc(List<UUID> lessonIds);

    /** Highest order_index within a lesson, or -1 if none — for max+1 assignment. */
    @Query("select coalesce(max(s.orderIndex), -1) from Section s where s.lessonId = :lessonId")
    int findMaxOrderIndex(@Param("lessonId") UUID lessonId);

    void deleteByLessonId(UUID lessonId);
}
