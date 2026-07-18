package vn.eduone.lesson.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.eduone.lesson.entity.Lesson;

import java.util.List;
import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {

    List<Lesson> findAllByOrderByOrderIndexAsc();

    /** Highest order_index among all lessons, or -1 if none — for max+1 assignment. */
    @Query("select coalesce(max(l.orderIndex), -1) from Lesson l")
    int findMaxOrderIndex();
}
