package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.eduone.examgeneration.entity.GeneratedExamAccessMode;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "generated_exams")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedExam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private UUID userId;

    private Long jobId;

    private String examName;

    private Integer leafUsed;

    private String examType;

    private String examSubType;

    private Boolean isGenerateDetailedSolution;

    private Boolean isGenerateImage;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String generatedContent;

    @Column(columnDefinition = "TEXT")
    private String questionReplacementMeta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private GeneratedExamAccessMode accessMode = GeneratedExamAccessMode.PRIVATE;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (accessMode == null) {
            accessMode = GeneratedExamAccessMode.PRIVATE;
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
