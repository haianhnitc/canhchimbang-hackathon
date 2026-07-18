package vn.eduone.lesson.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A section within a {@link Lesson}. Its {@code content} is the source text fed
 * to the AI when generating a video/slide for this section.
 *
 * A section points to its generated video/slide via {@code videoAssetId} /
 * {@code slideAssetId} (ids of {@code generated_assets} rows) — the "current"
 * asset for each type; regenerating overwrites the pointer. Quiz questions live
 * in {@link SectionQuestion} keyed by sectionId.
 */
@Entity
@Table(name = "sections",
        indexes = @Index(name = "idx_section_lesson", columnList = "lesson_id"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Section {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "lesson_id", nullable = false, columnDefinition = "uuid")
    private UUID lessonId;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(columnDefinition = "TEXT")
    private String content;

    /** Display order within its lesson. Auto-assigned (max+1) on create; stable sort key. */
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    /** Current generated video for this section (id of a generated_assets row); null if none. */
    @Column(name = "video_asset_id", columnDefinition = "uuid")
    private UUID videoAssetId;

    /** Current generated slide for this section (id of a generated_assets row); null if none. */
    @Column(name = "slide_asset_id", columnDefinition = "uuid")
    private UUID slideAssetId;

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
