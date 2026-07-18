package vn.eduone.recommendation.dto;

import lombok.Builder;
import lombok.Data;

/**
 * FE response for onboarding recommendation. {@code data} is the AI's structured
 * study plan, passed through unchanged (a plain Map/List so it serializes as
 * real JSON).
 */
@Data
@Builder
public class RecommendationResponseDTO {

    private int statusCode;
    private String message;
    private Object data;
}
