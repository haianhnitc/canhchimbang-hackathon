package vn.eduone.asset.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * One generated media asset (video now; slide/image later) and its stored file.
 *
 * Designed to be type-agnostic so new asset types never require a schema change:
 * columns cover what every media file has (owner, type, status, storage URL,
 * size, media dimensions), and the flexible {@code metadata} jsonb column holds
 * everything type-specific (video segments/objectives, slide page count, …).
 *
 * The table is created automatically by Hibernate (ddl-auto=update) on first
 * boot — no manual SQL. The id is generated in the JVM (GenerationType.UUID),
 * available right after save() without a DB round-trip.
 */
@Entity
@Table(name = "generated_assets",
        indexes = {
                @Index(name = "idx_generated_asset_user", columnList = "user_id"),
                @Index(name = "idx_generated_asset_course", columnList = "course_id")
        })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Owner of the request. Plain uuid column (no FK), matching cross-module convention. */
    @Column(name = "user_id", nullable = false, columnDefinition = "uuid")
    private UUID userId;

    /**
     * Course this asset was generated for. Nullable + no FK: generation is
     * course-based, but the Course table does not exist yet — this column is
     * here so linking later needs no schema change.
     */
    @Column(name = "course_id", columnDefinition = "uuid")
    private UUID courseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_type", nullable = false, length = 20)
    private AssetType assetType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssetStatus status;

    /** Storage backend, e.g. "cloudinary". */
    @Column(length = 40)
    private String provider;

    /** Public URL of the uploaded file; null until COMPLETED. */
    @Column(columnDefinition = "TEXT")
    private String url;

    /** Provider-side id (Cloudinary public_id), used to delete the file later. */
    @Column(name = "public_id")
    private String publicId;

    /** Cloudinary resource_type: video / image / raw. */
    @Column(name = "resource_type", length = 20)
    private String resourceType;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    /** For video/audio assets; null otherwise. */
    @Column(name = "duration_seconds")
    private Double durationSeconds;

    /** For video/image assets; null otherwise. */
    @Column
    private Integer width;

    @Column
    private Integer height;

    /** The raw input the asset was generated from (lecture content / prompt). */
    @Column(name = "source_input", columnDefinition = "TEXT")
    private String sourceInput;

    @Column(columnDefinition = "TEXT")
    private String requirement;

    /** Generation job id returned by the AI service. */
    @Column(name = "job_id", length = 64)
    private String jobId;

    /**
     * Flexible per-type extras (video segments, objectives, title, slide page
     * count, …). Stored as jsonb so new fields never need a schema change.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    /** Populated only when status = FAILED. */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (status == null) status = AssetStatus.PROCESSING;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
