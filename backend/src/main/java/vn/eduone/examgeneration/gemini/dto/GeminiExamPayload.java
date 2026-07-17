package vn.eduone.examgeneration.gemini.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Intermediate POJO that mirrors the JSON schema returned by the AI model.
 * Fields use snake_case via @JsonProperty to match the AI output format.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class GeminiExamPayload {

    private List<StimulusPayload> stimuli = new ArrayList<>();
    private List<QuestionPayload> questions = new ArrayList<>();

    // ─── Stimulus ────────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StimulusPayload {
        private String id;
        private String subject;
        private String title;

        @JsonProperty("shared_for_questions")
        private List<String> sharedForQuestions = new ArrayList<>();

        private StimulusContentPayload content;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StimulusContentPayload {
        private String text;

        @JsonProperty("table_content")
        private String tableContent;

        @JsonProperty("figure_content")
        private String figureContent;

        @JsonProperty("source_text")
        private String sourceText;

        @JsonProperty("source_url")
        private String sourceUrl;
    }

    // ─── Question ────────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class QuestionPayload {
        private Integer id;
        private String subject;

        @JsonProperty("question_type")
        private String questionType;

        @JsonProperty("stimulus_id")
        private String stimulusId;

        private String content;

        @JsonProperty("figure_content")
        private String figureContent;

        @JsonProperty("table_content")
        private String tableContent;

        private List<OptionPayload> options = new ArrayList<>();
        private AnswerPayload answer;
        private SolutionPayload solution;
        private MetadataPayload metadata;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OptionPayload {
        @JsonProperty("option_id")
        private String optionId;

        private String label;
        private String text;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AnswerPayload {
        @JsonProperty("answer_type")
        private String answerType;

        @JsonProperty("correct_option_id")
        private String correctOptionId;

        @JsonProperty("accepted_answers")
        private List<String> acceptedAnswers = new ArrayList<>();

        @JsonProperty("display_answer")
        private String displayAnswer;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SolutionPayload {
        private String explanation;

        @JsonProperty("final_answer_text")
        private String finalAnswerText;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetadataPayload {
        @JsonProperty("exam_section_id")
        private Integer examSectionId;

        private Integer grade;
        private String chapter;

        @JsonProperty("difficulty_level")
        private Integer difficultyLevel;

        @JsonProperty("assessment_target")
        private List<String> assessmentTarget = new ArrayList<>();

        private List<String> tags = new ArrayList<>();
    }
}
