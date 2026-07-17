package vn.eduone.examgeneration.examgenerator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.AnswerResult;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.Choice;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.ComparisonResult;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.ExamOutput;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.Explanation;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.FlatQuestionResponse;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.GeneratedQuestion;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.QuestionBody;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.QuestionSkeleton;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload;
import vn.eduone.examgeneration.gemini.dto.PromptRequest;
import vn.eduone.examgeneration.entity.PromptTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExamGeneratorMapper {

    private ExamGeneratorMapper() {
    }

    public static GeminiExamPayload toPayload(ObjectMapper objectMapper,
                                              PromptTemplate template,
                                              PromptRequest request,
                                              JsonNode dataNode) {
        if (dataNode == null || dataNode.isNull()) {
            return emptyPayload();
        }

        if (dataNode.isArray()) {
            if (looksLikeFlatQuestionArray(dataNode)) {
                return toPayloadFromFlatQuestions(objectMapper, template, request, dataNode);
            }

            GeminiExamPayload merged = emptyPayload();
            for (JsonNode item : dataNode) {
                mergeInto(merged, toPayload(objectMapper, template, request, item));
            }
            return merged;
        }

        if (looksLikeLegacyExamOutput(dataNode)) {
            ExamOutput output = objectMapper.convertValue(dataNode, ExamOutput.class);
            return toPayload(template, request, output);
        }

        GeminiExamPayload payload = objectMapper.convertValue(dataNode, GeminiExamPayload.class);
        return payload != null ? payload : emptyPayload();
    }

    private static GeminiExamPayload toPayloadFromFlatQuestions(ObjectMapper objectMapper,
                                                                PromptTemplate template,
                                                                PromptRequest request,
                                                                JsonNode dataNode) {
        GeminiExamPayload payload = emptyPayload();
        for (JsonNode item : dataNode) {
            FlatQuestionResponse question = objectMapper.convertValue(item, FlatQuestionResponse.class);
            payload.getQuestions().add(toQuestionPayload(template, request, question));
        }
        return payload;
    }

    public static GeminiExamPayload toPayload(PromptTemplate template, PromptRequest request, ExamOutput output) {
        GeminiExamPayload payload = emptyPayload();

        if (output == null || output.getQuestions() == null) {
            return payload;
        }

        for (GeneratedQuestion question : output.getQuestions()) {
            payload.getQuestions().add(toQuestionPayload(template, request, question));
        }
        return payload;
    }

    private static GeminiExamPayload emptyPayload() {
        GeminiExamPayload payload = new GeminiExamPayload();
        payload.setStimuli(new ArrayList<>());
        payload.setQuestions(new ArrayList<>());
        return payload;
    }

    private static boolean looksLikeLegacyExamOutput(JsonNode dataNode) {
        return dataNode.has("topic")
                || dataNode.has("total_questions")
                || dataNode.has("flagged_count");
    }

    private static boolean looksLikeFlatQuestionArray(JsonNode dataNode) {
        if (!dataNode.isArray() || dataNode.isEmpty()) {
            return false;
        }

        JsonNode first = dataNode.get(0);
        return first != null
                && first.isObject()
                && (first.has("question_text")
                || first.has("correct_answer")
                || first.has("additional_content")
                || first.has("type"));
    }

    private static void mergeInto(GeminiExamPayload target, GeminiExamPayload source) {
        if (target == null || source == null) {
            return;
        }
        if (source.getStimuli() != null && !source.getStimuli().isEmpty()) {
            if (target.getStimuli() == null) {
                target.setStimuli(new ArrayList<>());
            }
            target.getStimuli().addAll(source.getStimuli());
        }
        if (source.getQuestions() != null && !source.getQuestions().isEmpty()) {
            if (target.getQuestions() == null) {
                target.setQuestions(new ArrayList<>());
            }
            target.getQuestions().addAll(source.getQuestions());
        }
    }

    private static GeminiExamPayload.QuestionPayload toQuestionPayload(
            PromptTemplate template, PromptRequest request, GeneratedQuestion question) {
        QuestionSkeleton skeleton = question != null ? question.getSkeleton() : null;
        QuestionBody body = question != null ? question.getBody() : null;
        ComparisonResult comparison = question != null ? question.getComparison() : null;
        Explanation explanation = question != null ? question.getExplanation() : null;
        AnswerResult answer1 = question != null ? question.getAnswer1() : null;

        String questionType = skeleton != null ? skeleton.getQuestionType() : null;
        String finalAnswer = resolveFinalAnswer(comparison, explanation, answer1);
        boolean multipleChoice = isMultipleChoice(questionType);

        GeminiExamPayload.QuestionPayload payload = new GeminiExamPayload.QuestionPayload();
        payload.setSubject(resolveSubject(template, request));
        payload.setQuestionType(questionType);
        payload.setStimulusId(null);
        payload.setContent(body != null ? body.getQuestionText() : null);
        payload.setFigureContent(body != null ? question.getBody().getFigureContent() : null);
        payload.setTableContent(body != null ? question.getBody().getTableContent() : null);
        payload.setOptions(toOptions(body != null ? body.getChoices() : null));
        payload.setAnswer(toAnswerPayload(multipleChoice, finalAnswer));
        payload.setSolution(toSolutionPayload(explanation, comparison, finalAnswer));
        payload.setMetadata(toMetadataPayload(template, skeleton, comparison));
        return payload;
    }

    private static GeminiExamPayload.QuestionPayload toQuestionPayload(
            PromptTemplate template, PromptRequest request, FlatQuestionResponse question) {
        String questionType = question != null ? question.getType() : null;
        boolean multipleChoice = isMultipleChoice(questionType);
        String finalAnswer = resolveFlatQuestionFinalAnswer(question, multipleChoice);

        GeminiExamPayload.QuestionPayload payload = new GeminiExamPayload.QuestionPayload();
        payload.setId(question != null ? question.getId() : null);
        payload.setSubject(resolveSubject(template, request));
        payload.setQuestionType(questionType);
        payload.setStimulusId(null);
        payload.setContent(question != null ? question.getQuestionText() : null);
        payload.setFigureContent(resolveFigureContent(question));
        payload.setTableContent(resolveTableContent(question));
        payload.setOptions(toOptions(question != null ? question.getChoices() : null));
        payload.setAnswer(toAnswerPayload(multipleChoice, finalAnswer,
                question != null ? question.getCorrectAnswer() : null));
        payload.setSolution(toFlatQuestionSolutionPayload(question, finalAnswer));
        payload.setMetadata(toMetadataPayload(question));
        return payload;
    }

    private static List<GeminiExamPayload.OptionPayload> toOptions(List<Choice> choices) {
        if (choices == null || choices.isEmpty()) {
            return new ArrayList<>();
        }

        List<GeminiExamPayload.OptionPayload> options = new ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            Choice choice = choices.get(i);
            String label = choice != null && choice.getLabel() != null && !choice.getLabel().isBlank()
                    ? choice.getLabel().trim()
                    : String.valueOf((char) ('A' + i));

            GeminiExamPayload.OptionPayload option = new GeminiExamPayload.OptionPayload();
            option.setOptionId(label);
            option.setLabel(label);
            option.setText(choice != null ? choice.getText() : null);
            options.add(option);
        }
        return options;
    }

    private static GeminiExamPayload.AnswerPayload toAnswerPayload(boolean multipleChoice, String finalAnswer) {
        return toAnswerPayload(multipleChoice, finalAnswer, finalAnswer);
    }

    private static GeminiExamPayload.AnswerPayload toAnswerPayload(
            boolean multipleChoice, String displayAnswer, String canonicalAnswer) {
        GeminiExamPayload.AnswerPayload answer = new GeminiExamPayload.AnswerPayload();
        answer.setAnswerType(multipleChoice ? "multiple_choice" : "short_answer");
        answer.setDisplayAnswer(displayAnswer);
        answer.setCorrectOptionId(multipleChoice ? normalizeAnswerLabel(canonicalAnswer) : null);
        answer.setAcceptedAnswers(multipleChoice || isBlank(canonicalAnswer)
                ? new ArrayList<>()
                : new ArrayList<>(List.of(canonicalAnswer)));
        return answer;
    }

    private static GeminiExamPayload.SolutionPayload toSolutionPayload(
            Explanation explanation, ComparisonResult comparison, String finalAnswer) {
        GeminiExamPayload.SolutionPayload solution = new GeminiExamPayload.SolutionPayload();
        String finalExplanation = explanation != null ? explanation.getFinalExplanation() : null;
        solution.setExplanation(finalExplanation);
        solution.setFinalAnswerText(finalAnswer);
        return solution;
    }

    private static GeminiExamPayload.SolutionPayload toFlatQuestionSolutionPayload(
            FlatQuestionResponse question, String finalAnswer) {
        GeminiExamPayload.SolutionPayload solution = new GeminiExamPayload.SolutionPayload();
        solution.setExplanation(null);
        solution.setFinalAnswerText(finalAnswer);
        return solution;
    }

    private static GeminiExamPayload.MetadataPayload toMetadataPayload(
            PromptTemplate template, QuestionSkeleton skeleton, ComparisonResult comparison) {
        GeminiExamPayload.MetadataPayload metadata = new GeminiExamPayload.MetadataPayload();
        metadata.setExamSectionId(null);
        metadata.setGrade(null);
        metadata.setChapter(template != null ? template.getName() : null);
        metadata.setDifficultyLevel(mapDifficultyLevel(skeleton != null ? skeleton.getDifficulty() : null));
        metadata.setAssessmentTarget(nonBlankList(skeleton != null ? skeleton.getBloomLevel() : null));
        metadata.setTags(nonBlankList(
                skeleton != null ? skeleton.getKnowledgeDomain() : null,
                comparison != null ? comparison.getStatus() : null));
        return metadata;
    }

    private static GeminiExamPayload.MetadataPayload toMetadataPayload(FlatQuestionResponse question) {
        GeminiExamPayload.MetadataPayload metadata = new GeminiExamPayload.MetadataPayload();
        metadata.setExamSectionId(null);
        metadata.setGrade(null);
        metadata.setChapter(question != null ? trimToNull(question.getTopic()) : null);
        metadata.setDifficultyLevel(mapDifficultyLevel(question != null ? question.getDifficulty() : null));
        metadata.setAssessmentTarget(new ArrayList<>());
        metadata.setTags(new ArrayList<>());
        return metadata;
    }

    private static String resolveSubject(PromptTemplate template, PromptRequest request) {
        if (request != null && request.getSubjectName() != null && !request.getSubjectName().isBlank()) {
            return request.getSubjectName().trim();
        }
        if (request != null && request.getSectionCode() != null && !request.getSectionCode().isBlank()) {
            return request.getSectionCode().trim();
        }
        return template != null ? template.getName() : null;
    }

    private static String resolveFinalAnswer(ComparisonResult comparison, Explanation explanation, AnswerResult answer1) {
        if (comparison != null && !isBlank(comparison.getFinalAnswer())) {
            return comparison.getFinalAnswer().trim();
        }
        if (explanation != null && !isBlank(explanation.getAnswer())) {
            return explanation.getAnswer().trim();
        }
        if (answer1 != null && !isBlank(answer1.getAnswer())) {
            return answer1.getAnswer().trim();
        }
        return null;
    }

    private static String resolveFlatQuestionFinalAnswer(FlatQuestionResponse question, boolean multipleChoice) {
        if (question == null) {
            return null;
        }

        if (multipleChoice && !isBlank(question.getAnswer())) {
            return question.getAnswer().trim();
        }

        if (!isBlank(question.getCorrectAnswer())) {
            return question.getCorrectAnswer().trim();
        }

        if (!isBlank(question.getAnswer())) {
            return question.getAnswer().trim();
        }

        return null;
    }

    private static String resolveFigureContent(FlatQuestionResponse question) {
        if (question == null) {
            return null;
        }
        if ("table".equalsIgnoreCase(trimToNull(question.getAdditionalContent()))) {
            return null;
        }
        return trimToNull(question.getFigureContent());
    }

    private static String resolveTableContent(FlatQuestionResponse question) {
        if (question == null) {
            return null;
        }
        if ("figure".equalsIgnoreCase(trimToNull(question.getAdditionalContent()))) {
            return null;
        }
        return trimToNull(question.getTableContent());
    }

    private static boolean isMultipleChoice(String questionType) {
        return "multiple_choice".equalsIgnoreCase(questionType);
    }

    private static String normalizeAnswerLabel(String answer) {
        return isBlank(answer) ? null : answer.trim().toUpperCase(Locale.ROOT);
    }

    private static Integer mapDifficultyLevel(String difficulty) {
        if (difficulty == null) {
            return null;
        }
        return switch (difficulty.trim().toLowerCase(Locale.ROOT)) {
            case "easy" -> 1;
            case "medium" -> 2;
            case "hard" -> 3;
            default -> null;
        };
    }

    private static List<String> nonBlankList(String... values) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (!isBlank(value)) {
                result.add(value.trim());
            }
        }
        return result;
    }

    private static String joinNonBlank(String first, String second) {
        List<String> values = new ArrayList<>();
        if (!isBlank(first)) {
            values.add(first.trim());
        }
        if (!isBlank(second)) {
            values.add(second.trim());
        }
        return values.isEmpty() ? null : String.join("\n\n", values);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String trimToNull(String value) {
        return isBlank(value) || "none".equalsIgnoreCase(value.trim()) ? null : value.trim();
    }
}
