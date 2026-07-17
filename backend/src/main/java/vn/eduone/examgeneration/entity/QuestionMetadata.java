package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
@Embeddable
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QuestionMetadata {

    @Column(name = "exam_section_id", nullable = true)
    private Integer examSectionId;

    private Integer grade;

    private String chapter;

    private Integer difficultyLevel;

    @ElementCollection
    @CollectionTable(name = "question_assessment_targets", joinColumns = @JoinColumn(name = "question_id"))
    @Column(name = "assessment_target")
    @Builder.Default
    private List<String> assessmentTarget = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "question_tags", joinColumns = @JoinColumn(name = "question_id"))
    @Column(name = "tag")
    @Builder.Default
    private List<String> tags = new ArrayList<>();
}
