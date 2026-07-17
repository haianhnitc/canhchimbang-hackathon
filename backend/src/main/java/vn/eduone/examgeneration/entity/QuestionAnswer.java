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
public class QuestionAnswer {

    private String answerType;

    private String correctOptionId;

    @ElementCollection
    @CollectionTable(name = "question_accepted_answers", joinColumns = @JoinColumn(name = "question_id"))
    @Column(name = "accepted_answer")
    @Builder.Default
    private List<String> acceptedAnswers = new ArrayList<>();

    private String displayAnswer;
}