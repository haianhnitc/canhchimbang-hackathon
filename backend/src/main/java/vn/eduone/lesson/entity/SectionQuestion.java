package vn.eduone.lesson.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * One multiple-choice quiz question for a {@link Section}.
 *
 * {@code options} is stored as a single text line holding all four choices, e.g.
 * "A. Con mèo / B. Con chó / C. Con lợn / D. Con gà" (kept verbatim, returned to
 * the frontend as-is), and {@code answer} marks the correct letter A–D.
 */
@Entity
@Table(name = "section_questions",
        indexes = @Index(name = "idx_section_question_section", columnList = "section_id"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SectionQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "section_id", nullable = false, columnDefinition = "uuid")
    private UUID sectionId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    /** All four choices on one line: "A. ... / B. ... / C. ... / D. ...". */
    @Column(columnDefinition = "TEXT")
    private String options;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuizAnswer answer;

    /** Order within its section, assigned from the AI's question sequence on import. */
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
