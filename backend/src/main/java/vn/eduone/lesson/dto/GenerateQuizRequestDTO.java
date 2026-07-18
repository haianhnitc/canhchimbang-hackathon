package vn.eduone.lesson.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * Request for AI-generating a section's quiz in one click
 * (POST /api/v1/sections/{sectionId}/questions/generate). The target section is
 * taken from the URL path; the backend derives the AI {@code topic} from the
 * section. figure/table are not exposed — section quizzes are text-only A–D MCQs.
 */
@Data
public class GenerateQuizRequestDTO {

    @Min(value = 1, message = "numQuestions must be at least 1")
    @Max(value = 20, message = "numQuestions must be at most 20")
    private Integer numQuestions = 5;

    /**
     * Optional difficulty split. If any is set they must sum to numQuestions
     * (validated AI-side); if all are null the AI distributes evenly.
     */
    @Min(value = 0, message = "easy must be >= 0")
    private Integer easy;

    @Min(value = 0, message = "medium must be >= 0")
    private Integer medium;

    @Min(value = 0, message = "hard must be >= 0")
    private Integer hard;

    /** Optional free-text guidance injected into the AI prompts. */
    private String requirement;
}
