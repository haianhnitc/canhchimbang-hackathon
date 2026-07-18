package vn.eduone.lesson.quizgenerator;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Wire models for the AI quiz service (POST /exams/generate). Request fields
 * mirror ai/src/materials/exam/schemas.py (GenerateExamRequest).
 *
 * The AI wraps its output in {status_code, message, data}, where {@code data} is
 * the formatted exam text — one {@code #Question/#Option/#Answer} block per
 * question, which {@code QuizTextParser} parses into rows.
 */
public final class QuizGeneratorModels {

    private QuizGeneratorModels() {
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerateRequest {
        private String topic;

        @JsonProperty("num_questions")
        private Integer numQuestions;

        private Integer easy;
        private Integer medium;
        private Integer hard;
        private Integer figure;
        private Integer table;

        private String requirement;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GenerateResponse {
        @JsonProperty("status_code")
        private Integer statusCode;

        private String message;

        /** The formatted exam text: raw #Question/#Option/#Answer blocks. */
        private JsonNode data;
    }
}
