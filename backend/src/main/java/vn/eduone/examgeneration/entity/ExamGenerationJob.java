package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "exam_generation_jobs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamGenerationJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID userId;

    private String examCode;

    private String examName;

    private String examType;

    private String examSubType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blueprint_id")
    private ExamBlueprint blueprint;

    @Column(nullable = false)
    private String status; // PENDING, RUNNING, SUCCESS, FAILED

    private Integer requiredLeaves;

    @Column(nullable = false)
    @Builder.Default
    private Boolean leavesRefunded = false;

    private Long generatedExamId;

    @Column(columnDefinition = "TEXT")
    private String lastEventJson;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime completedAt;

    @PrePersist
    void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
