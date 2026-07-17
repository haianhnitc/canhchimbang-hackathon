package vn.eduone.examgeneration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "generated_exam_edit_history")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratedExamEditHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generated_exam_id", nullable = false)
    private GeneratedExam generatedExam;

    @Column(nullable = false)
    private LocalDateTime editedAt;

    @Column(nullable = false, length = 255)
    private String action;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false, length = 255)
    private String editedBy;

    @PrePersist
    void prePersist() {
        if (editedAt == null) {
            editedAt = LocalDateTime.now();
        }
    }
}
