package vn.eduone.recommendation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * FE request for onboarding recommendation. {@code surveyText} is the raw
 * survey blob, one answered question per line:
 * {@code Q<id>|<question>|<code or empty>|<answer>} (multiple-choice answers
 * ';'-separated).
 *
 * Accepts either {@code surveyText} or {@code survey_text} so it doesn't matter
 * which casing the frontend sends.
 */
@Data
public class GenerateRecommendationRequestDTO {

    @NotBlank(message = "surveyText is required")
    @JsonAlias("survey_text")
    private String surveyText;
}
