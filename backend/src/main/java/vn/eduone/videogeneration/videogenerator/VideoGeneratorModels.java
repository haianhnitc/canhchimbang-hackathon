package vn.eduone.videogeneration.videogenerator;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Wire models for the AI video service (POST /videos/generate).
 * Field names mirror ai/src/materials/video/schemas.py. The AI service uploads
 * the finished mp4 to Cloudinary itself and returns only the URL + metadata.
 */
public final class VideoGeneratorModels {

    private VideoGeneratorModels() {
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
    public static class GenerateResponse {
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
