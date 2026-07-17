package vn.eduone.examgeneration.examgenerator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

public final class ExamGeneratorModels {

    private ExamGeneratorModels() {
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerateRequest {
        private String topic;

        @JsonProperty("num_questions")
        private Integer numQuestions;

        private Integer mc;
        private Integer figure;
        private Integer table;
        private Integer easy;
        private Integer medium;
        private Integer hard;
        private Boolean debug;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GenerateResponse {
        @JsonProperty("status_code")
        private Integer statusCode;

        private String message;
        private JsonNode data;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExamOutput {
        private String topic;

        @JsonProperty("total_questions")
        private Integer totalQuestions;

        private List<GeneratedQuestion> questions = new ArrayList<>();

        @JsonProperty("flagged_count")
        private Integer flaggedCount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FlatQuestionResponse {
        private Integer id;
        private String topic;

        @JsonProperty("question_text")
        private String questionText;

        private List<Choice> choices = new ArrayList<>();
        private String answer;

        @JsonProperty("correct_answer")
        private String correctAnswer;

        @JsonProperty("additional_content")
        private String additionalContent;

        @JsonProperty("figure_content")
        private String figureContent;

        @JsonProperty("table_content")
        private String tableContent;

        private String difficulty;
        private String type;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GeneratedQuestion {
        private Integer index;
        private QuestionSkeleton skeleton;
        private QuestionBody body;

        @JsonProperty("answer_1")
        private AnswerResult answer1;

        private Explanation explanation;
        private ComparisonResult comparison;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class QuestionSkeleton {
        @JsonProperty("question_type")
        private String questionType;

        private String difficulty;

        @JsonProperty("bloom_level")
        private String bloomLevel;

        @JsonProperty("knowledge_domain")
        private String knowledgeDomain;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class QuestionBody {
        @JsonProperty("question_text")
        private String questionText;

        private List<Choice> choices = new ArrayList<>();

        @JsonProperty("figure_content")
        private String figureContent;

        @JsonProperty("table_content")
        private String tableContent;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Choice {
        private String label;
        private String text;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AnswerResult {
        private String answer;
        private Double confidence;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Explanation {
        @JsonProperty("chain_of_thought")
        private String chainOfThought;

        private String answer;

        @JsonProperty("final_explanation")
        private String finalExplanation;

        private Double confidence;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ComparisonResult {
        @JsonProperty("answer_1")
        private String answer1;

        @JsonProperty("answer_2")
        private String answer2;

        private Boolean match;
        private String justification;

        @JsonProperty("final_answer")
        private String finalAnswer;

        private String status;

        @JsonProperty("regen_attempts")
        private Integer regenAttempts;
    }
}
