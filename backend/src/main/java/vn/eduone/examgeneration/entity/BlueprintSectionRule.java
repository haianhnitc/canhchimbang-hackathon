package vn.eduone.examgeneration.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "blueprint_section_rules")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlueprintSectionRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "blueprint_id", nullable = false)
    private ExamBlueprint blueprint;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "section_id", nullable = false)
    private ExamSection section;

    @Column(nullable = false)
    @Builder.Default
    private Integer displayOrder = 1;

    @Column(nullable = false)
    @Builder.Default
    private Boolean requiredSection = true;

    @Column(nullable = false)
    @Builder.Default
    private Integer minSubjectsToChoose = 1;

    @Column(nullable = false)
    @Builder.Default
    private Integer maxSubjectsToChoose = 1;

    @Column(nullable = false)
    @Builder.Default
    private Integer fullQuestionCount = 40;

    @Column(nullable = false)
    @Builder.Default
    private Integer placementQuestionCount = 20;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;
}
