package vn.eduone.slidegeneration.slidegenerator;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Wire models for the AI slide service (POST /slides/plan, POST /slides/generate).
 * Field names mirror ai/src/materials/slide/schemas.py. The AI service uploads
 * the finished .pptx to Cloudinary itself and returns only the URL + metadata.
 */
public final class SlideGeneratorModels {

    private SlideGeneratorModels() {
    }

    // ── Step 1: POST /slides/plan ────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LessonInput {
        private String title;
        private String summary;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlanRequest {
        private LessonInput lesson;

        @JsonProperty("num_slides")
        private Integer numSlides;

        @JsonProperty("style_prompt")
        private String stylePrompt;

        @JsonProperty("template_id")
        private String templateId;
    }

    // ── SlidePlan: /plan output → (FE edits) → /generate input ───────────────
    // Round-trips through the frontend, so it must both deserialize (from AI /
    // from FE) and serialize (to FE / to AI) cleanly.

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PlaceholderValue {
        @NotNull
        private String key;

        /** One entry per paragraph/line; a single-line placeholder is a 1-item list. */
        private List<String> content;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SlideItem {
        @JsonProperty("layout_id")
        @NotNull
        private String layoutId;

        @Valid
        private List<PlaceholderValue> placeholders;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SlidePlan {
        @JsonProperty("template_id")
        @NotNull(message = "template_id is required")
        private String templateId;

        // Round-tripped from /plan back to /generate: the AI SlidePlan requires
        // both, so they must survive the plan → frontend → generate round trip.
        @JsonProperty("num_slides")
        @NotNull(message = "num_slides is required")
        private Integer numSlides;

        @JsonProperty("num_slide_sections")
        @NotNull(message = "num_slide_sections is required")
        private Integer numSlideSections;

        @Valid
        @NotEmpty(message = "slides must contain at least one slide")
        private List<SlideItem> slides;
    }

    // ── Step 2: POST /slides/generate response ───────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GenerateResponse {
        @JsonProperty("status_code")
        private Integer statusCode;

        private String message;

        @JsonProperty("job_id")
        private String jobId;

        /** Cloudinary upload result. */
        private Asset asset;

        /** Type-specific extras (template_id, slide_count); stored as jsonb. */
        private JsonNode metadata;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Asset {
        private String provider;
        private String url;

        @JsonProperty("public_id")
        private String publicId;

        @JsonProperty("resource_type")
        private String resourceType;

        private Long bytes;
        private String format;

        @JsonProperty("duration_seconds")
        private Double durationSeconds;

        private Integer width;
        private Integer height;
    }
}
