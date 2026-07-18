package vn.eduone.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.eduone.lesson.entity.QuizAnswer;

import java.util.UUID;

@Data
public class SectionQuestionRequestDTO {

    @NotNull(message = "sectionId is required")
    private UUID sectionId;

    @NotBlank(message = "question is required")
    private String question;

    /** All four choices on one line: "A. ... / B. ... / C. ... / D. ...". */
    private String options;

    @NotNull(message = "answer is required")
    private QuizAnswer answer;

    private Integer orderIndex;
}
