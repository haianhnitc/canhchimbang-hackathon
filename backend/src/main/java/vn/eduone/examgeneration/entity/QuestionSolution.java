package vn.eduone.examgeneration.entity;

import jakarta.persistence.*;
import lombok.*;

@Embeddable
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QuestionSolution {

    @Column(columnDefinition = "TEXT")
    private String explanation;

    private String finalAnswerText;
}