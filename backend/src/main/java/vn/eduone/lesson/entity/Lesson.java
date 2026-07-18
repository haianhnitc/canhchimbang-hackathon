package vn.eduone.lesson.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A lesson (one teaching session) made up of ordered {@link Section}s.
 *
 * Table auto-created by Hibernate (ddl-auto=update). Cross-module references
 * (courseId) are plain uuid columns without FK constraints, matching the
 * convention used by {@code RefreshToken} / {@code GeneratedAsset}.
 */
@Entity
@Table(name = "lessons",
        indexes = @Index(name = "idx_lesson_course", columnList = "course_id"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Course this lesson belongs to. Nullable + no FK: Course table not built yet. */
    @Column(name = "course_id", columnDefinition = "uuid")
    private UUID courseId;

    @Column(nullable = false)
    private String title;

    /** Display order among lessons. Auto-assigned (max+1) on create; stable sort key. */
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
