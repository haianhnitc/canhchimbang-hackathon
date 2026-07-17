package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "exam_blueprints")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamBlueprint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    private String logoUrl;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Integer isActive = 0;

    @Column(nullable = false)
    @Builder.Default
    private Boolean allowFullMode = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean allowPracticeMode = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean allowImageGeneration = false;

    @Column(nullable = false)
    @Builder.Default
    private Integer defaultFigureRatioPercent = 20;

    private Boolean active;
}
