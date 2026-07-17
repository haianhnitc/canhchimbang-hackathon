package vn.eduone.examgeneration.gemini;

import vn.eduone.examgeneration.dto.response.*;
import vn.eduone.examgeneration.entity.*;
import vn.eduone.examgeneration.gemini.dto.GeminiExamPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Utility class for mapping between GeminiExamPayload (AI response) and
 * domain entities / response DTOs.
 */
public final class ExamGenerationMapper {

    private ExamGenerationMapper() {
    }

    // ─── Payload → Entity ─────────────────────────────────────────────────────

    public static Stimulus toStimulusEntity(GeminiExamPayload.StimulusPayload payload) {
        GeminiExamPayload.StimulusContentPayload c = payload.getContent();
        StimulusContent content = StimulusContent.builder()
                .text(c != null ? c.getText() : null)
                .tableContent(c != null ? c.getTableContent() : null)
                .figureContent(c != null ? c.getFigureContent() : null)
                .sourceText(c != null ? c.getSourceText() : null)
                .sourceUrl(c != null ? c.getSourceUrl() : null)
                .build();

        return Stimulus.builder()
                .subject(payload.getSubject())
                .title(payload.getTitle())
                .content(content)
                .build();
    }

    public static Question toQuestionEntity(
            GeminiExamPayload.QuestionPayload payload,
            Map<String, Stimulus> stimulusMap) {

        Stimulus stimulus = payload.getStimulusId() != null
                ? stimulusMap.get(payload.getStimulusId())
                : null;

        List<QuestionOption> options = payload.getOptions() != null
                ? payload.getOptions().stream()
                .map(ExamGenerationMapper::toOptionEntity)
                .collect(Collectors.toList())
                : new ArrayList<>();

        QuestionAnswer answer = toAnswerEmbeddable(payload.getAnswer());
        QuestionSolution solution = toSolutionEmbeddable(payload.getSolution());
        QuestionMetadata metadata = toMetadataEmbeddable(payload.getMetadata());

        Question question = Question.builder()
                .subject(payload.getSubject())
                .questionType(payload.getQuestionType())
                .stimulus(stimulus)
                .content(payload.getContent())
                .figureContent(payload.getFigureContent())
                .tableContent(payload.getTableContent())
                .answer(answer)
                .solution(solution)
                .metadata(metadata)
                .options(new ArrayList<>())
                .build();

        options.forEach(opt -> {
            opt.setQuestion(question);
            question.getOptions().add(opt);
        });

        return question;
    }

    private static QuestionOption toOptionEntity(GeminiExamPayload.OptionPayload p) {
        return QuestionOption.builder()
                .optionId(p.getOptionId())
                .label(p.getLabel())
                .text(p.getText())
                .build();
    }

    private static QuestionAnswer toAnswerEmbeddable(GeminiExamPayload.AnswerPayload p) {
        if (p == null) return new QuestionAnswer();
        return QuestionAnswer.builder()
                .answerType(p.getAnswerType())
                .correctOptionId(p.getCorrectOptionId())
                .acceptedAnswers(p.getAcceptedAnswers() != null ? p.getAcceptedAnswers() : new ArrayList<>())
                .displayAnswer(p.getDisplayAnswer())
                .build();
    }

    private static QuestionSolution toSolutionEmbeddable(GeminiExamPayload.SolutionPayload p) {
        if (p == null) return new QuestionSolution();
        return QuestionSolution.builder()
                .explanation(p.getExplanation())
                .finalAnswerText(p.getFinalAnswerText())
                .build();
    }

    private static QuestionMetadata toMetadataEmbeddable(GeminiExamPayload.MetadataPayload p) {
        if (p == null) return new QuestionMetadata();
        return QuestionMetadata.builder()
                .examSectionId(p.getExamSectionId())
                .grade(p.getGrade())
                .chapter(p.getChapter())
                .difficultyLevel(p.getDifficultyLevel())
                .assessmentTarget(p.getAssessmentTarget() != null ? p.getAssessmentTarget() : new ArrayList<>())
                .tags(p.getTags() != null ? p.getTags() : new ArrayList<>())
                .build();
    }

    // ─── Payload → ResponseDTO ────────────────────────────────────────────────

    public static ExamResponseDTO toExamResponseDTO(GeminiExamPayload payload) {
        List<StimulusResponseDTO> stimuli = payload.getStimuli() != null
                ? payload.getStimuli().stream()
                .map(ExamGenerationMapper::toStimulusResponseDTO)
                .collect(Collectors.toList())
                : new ArrayList<>();

        List<QuestionResponseDTO> questions = payload.getQuestions() != null
                ? payload.getQuestions().stream()
                .map(ExamGenerationMapper::toQuestionResponseDTO)
                .collect(Collectors.toList())
                : new ArrayList<>();

        return ExamResponseDTO.builder()
                .stimuli(stimuli)
                .questions(questions)
                .build();
    }

    public static StimulusResponseDTO toStimulusResponseDTO(GeminiExamPayload.StimulusPayload p) {
        GeminiExamPayload.StimulusContentPayload c = p.getContent();
        StimulusContentResponseDTO contentDTO = c == null ? null : StimulusContentResponseDTO.builder()
                .text(c.getText())
                .tableContent(c.getTableContent())
                .figureContent(c.getFigureContent())
                .sourceText(c.getSourceText())
                .sourceUrl(c.getSourceUrl())
                .build();

        return StimulusResponseDTO.builder()
                .id(p.getId())
                .subject(p.getSubject())
                .title(p.getTitle())
                .sharedForQuestions(p.getSharedForQuestions())
                .content(contentDTO)
                .build();
    }

    public static QuestionResponseDTO toQuestionResponseDTO(GeminiExamPayload.QuestionPayload p) {
        List<QuestionOptionResponseDTO> options = p.getOptions() != null
                ? p.getOptions().stream()
                .map(o -> QuestionOptionResponseDTO.builder()
                        .optionId(o.getOptionId())
                        .label(o.getLabel())
                        .text(o.getText())
                        .build())
                .collect(Collectors.toList())
                : new ArrayList<>();

        QuestionAnswerResponseDTO answer = p.getAnswer() == null ? null :
                QuestionAnswerResponseDTO.builder()
                        .answerType(p.getAnswer().getAnswerType())
                        .correctOptionId(p.getAnswer().getCorrectOptionId())
                        .acceptedAnswers(p.getAnswer().getAcceptedAnswers())
                        .displayAnswer(p.getAnswer().getDisplayAnswer())
                        .build();

        QuestionSolutionResponseDTO solution = p.getSolution() == null ? null :
                QuestionSolutionResponseDTO.builder()
                        .explanation(p.getSolution().getExplanation())
                        .finalAnswerText(p.getSolution().getFinalAnswerText())
                        .build();

        QuestionMetadataResponseDTO metadata = p.getMetadata() == null ? null :
                QuestionMetadataResponseDTO.builder()
                        .examSectionId(p.getMetadata().getExamSectionId())
                        .grade(p.getMetadata().getGrade())
                        .chapter(p.getMetadata().getChapter())
                        .difficultyLevel(p.getMetadata().getDifficultyLevel())
                        .assessmentTarget(p.getMetadata().getAssessmentTarget())
                        .tags(p.getMetadata().getTags())
                        .build();

        return QuestionResponseDTO.builder()
                .id(p.getId())
                .subject(p.getSubject())
                .questionType(p.getQuestionType())
                .stimulusId(p.getStimulusId())
                .content(p.getContent())
                .figureContent(p.getFigureContent())
                .tableContent(p.getTableContent())
                .options(options)
                .answer(answer)
                .solution(solution)
                .metadata(metadata)
                .build();
    }

    // ─── Merge helpers ────────────────────────────────────────────────────────

    /**
     * Merges multiple payloads into one, accumulating all stimuli and questions.
     */
    public static GeminiExamPayload merge(List<GeminiExamPayload> payloads) {
        GeminiExamPayload merged = new GeminiExamPayload();
        merged.setStimuli(new ArrayList<>());
        merged.setQuestions(new ArrayList<>());
        for (GeminiExamPayload p : payloads) {
            if (p.getStimuli() != null) merged.getStimuli().addAll(p.getStimuli());
            if (p.getQuestions() != null) merged.getQuestions().addAll(p.getQuestions());
        }
        return merged;
    }
}
