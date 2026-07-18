package vn.eduone.videogeneration.videogenerator;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Wire models for the AI video service.
 *   - POST /videos/content (step 1): plan the video content + timeline
 *   - POST /videos/render (step 2): render the (edited) timeline to mp4
 *
 * Field names mirror ai/src/materials/video/schemas.py. The AI service uploads
 * the finished mp4 to Cloudinary itself and returns only the URL + metadata.
 */
public final class VideoGeneratorModels {

    private VideoGeneratorModels() {
    }

    // ── Step 1: POST /videos/content ────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlanVideoContentRequest {
        private String topic;

        @JsonProperty("lecture_content")
        private String lectureContent;

        @JsonProperty("duration_minutes")
        private Integer durationMinutes;

        private String requirement;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TimelineSegment {
        @NotNull
        private Integer index;

        @NotNull
        @NotEmpty
        private String title;

        @JsonProperty("narration_script")
        @NotNull
        @NotEmpty
        private String narrationScript;

        @JsonProperty("visual_notes")
        private String visualNotes = "";

        @JsonProperty("planned_duration_seconds")
        private Double plannedDurationSeconds;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VideoContentPlanResponse {
        @JsonProperty("status_code")
        private Integer statusCode;

        private String message;
        private String title;

        @JsonProperty("learning_objectives")
        private List<String> learningObjectives;

        /** The AI returns each concept as {term, definition}, not a plain string. */
        @JsonProperty("key_concepts")
        private List<KeyConcept> keyConcepts;

        @JsonProperty("clarified_content")
        private String clarifiedContent;

        private List<TimelineSegment> segments;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KeyConcept {
        private String term;
        private String definition;
    }

    // ── Step 2: POST /videos/render ────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerateVideoFromSegmentsRequest {
        private String title;

        private List<TimelineSegment> segments;
        private String voice;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerateRequest {
        private String topic;

        @JsonProperty("lecture_content")
        private String lectureContent;

        @JsonProperty("duration_minutes")
        private Integer durationMinutes;

        private String requirement;
        private String voice;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GenerateVideoResponse {
        @JsonProperty("status_code")
        private Integer statusCode;

        private String message;

        @JsonProperty("job_id")
        private String jobId;

        /** Cloudinary upload result. */
        private Asset asset;

        /** Type-specific extras (title, objectives, segments, …); stored as jsonb. */
        private JsonNode metadata;
    }

    // ── Alias for backward compatibility (one-shot /videos/generate) ────────

    public static class GenerateResponse extends GenerateVideoResponse {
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
