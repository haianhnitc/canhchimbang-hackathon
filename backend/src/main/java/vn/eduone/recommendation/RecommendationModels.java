package vn.eduone.recommendation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Wire models for the AI recommendation service (POST /recommendations/generate).
 * Field names mirror ai/src/materials/recommendation/schemas.py.
 */
public final class RecommendationModels {

    private RecommendationModels() {
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerateRequest {
        @JsonProperty("survey_text")
        private String surveyText;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GenerateResponse {
        @JsonProperty("status_code")
        private Integer statusCode;

        private String message;

        /**
         * Structured recommendation (learner_profile, weekly_study_hours,
         * study_plan, recommended_projects, focus_topics). Kept as a raw node and
         * passed straight through to the frontend so the backend never breaks when
         * the AI adds or renames fields.
         */
        private JsonNode data;
    }
}
