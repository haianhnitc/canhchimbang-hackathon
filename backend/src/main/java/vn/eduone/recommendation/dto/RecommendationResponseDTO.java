package vn.eduone.recommendation.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Data;

/**
 * FE response for onboarding recommendation. {@code data} is the AI's structured
 * study plan, passed through unchanged.
 */
@Data
@Builder
public class RecommendationResponseDTO {

    private int statusCode;
    private String message;
    private JsonNode data;
}
