package vn.eduone.examgeneration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.eduone.examgeneration.dto.request.CreateGeneratedExamEditHistoryRequestDTO;
import vn.eduone.examgeneration.dto.request.UpdateGeneratedExamAccessRequestDTO;
import vn.eduone.examgeneration.dto.request.UpdateGeneratedExamQuestionRequestDTO;
import vn.eduone.examgeneration.dto.response.GeneratedExamAccessPermissionResponseDTO;
import vn.eduone.examgeneration.dto.response.GeneratedExamEditHistoryResponseDTO;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.examgeneration.dto.response.ExamResponseDTO;
import vn.eduone.examgeneration.dto.response.GeneratedExamHistoryItemDTO;
import vn.eduone.examgeneration.dto.response.QuestionAnswerResponseDTO;
import vn.eduone.examgeneration.dto.response.QuestionOptionResponseDTO;
import vn.eduone.examgeneration.dto.response.QuestionResponseDTO;
import vn.eduone.examgeneration.dto.response.QuestionSolutionResponseDTO;
import vn.eduone.examgeneration.entity.GeneratedExamAccessMode;
import vn.eduone.examgeneration.entity.GeneratedExamEditHistory;
import vn.eduone.examgeneration.entity.GeneratedExam;
import vn.eduone.examgeneration.entity.GeneratedExamPermission;
import vn.eduone.examgeneration.repository.GeneratedExamEditHistoryRepository;
import vn.eduone.examgeneration.repository.GeneratedExamRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GeneratedExamService {

    private final GeneratedExamRepository generatedExamRepository;
    private final GeneratedExamEditHistoryRepository generatedExamEditHistoryRepository;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    @Transactional
    public GeneratedExam save(UUID userId,
                              Long jobId,
                              String examName,
                              Integer leafUsed,
                              String examType,
                              String examSubType,
                              Boolean isGenerateDetailedSolution,
                              Boolean isGenerateImage,
                              List<ExamResponseDTO> generatedContent) {
        GeneratedExam exam = GeneratedExam.builder()
                .userId(userId)
                .jobId(jobId)
                .examName(examName)
                .leafUsed(leafUsed)
                .examType(examType)
                .examSubType(examSubType)
                .isGenerateDetailedSolution(Boolean.TRUE.equals(isGenerateDetailedSolution))
                .isGenerateImage(Boolean.TRUE.equals(isGenerateImage))
                .generatedContent(serialize(generatedContent))
                .questionReplacementMeta(serializeReplacementMeta(new QuestionReplacementMeta()))
                .accessMode(GeneratedExamAccessMode.PRIVATE)
                .build();
        return generatedExamRepository.save(exam);
    }

    @Transactional(readOnly = true)
    public List<ExamResponseDTO> getGeneratedContent(Long examId, UUID userId) {
        GeneratedExam exam = findExamOrThrow(examId);
        requireViewAccess(exam, userId);
        List<ExamResponseDTO> content = deserialize(exam.getGeneratedContent());
        return applyResponseVisibilityRules(
                content,
                exam.getIsGenerateDetailedSolution(),
                exam.getIsGenerateImage());
    }

    @Transactional(readOnly = true)
    public GeneratedExamAccessPermissionResponseDTO getAccessPermission(Long examId, UUID userId) {
        GeneratedExam exam = findExamOrThrow(examId);
        return toAccessPermissionResponse(exam, resolvePermission(exam, userId));
    }

    @Transactional
    public GeneratedExamAccessPermissionResponseDTO updateAccessPermission(Long examId,
                                                                           UUID userId,
                                                                           UpdateGeneratedExamAccessRequestDTO request) {
        if (request == null || request.getAccessMode() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Access mode is required");
        }

        GeneratedExam exam = generatedExamRepository.findWithLockById(examId)
                .orElseThrow(() -> new RuntimeException("Generated exam not found with id: " + examId));
        requireEditAccess(exam, userId);

        exam.setAccessMode(request.getAccessMode());
        generatedExamRepository.save(exam);
        return toAccessPermissionResponse(exam, resolvePermission(exam, userId));
    }

    @Transactional(readOnly = true)
    public List<GeneratedExamHistoryItemDTO> getHistory(UUID userId) {
        return generatedExamRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toHistoryItem)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GeneratedExamHistoryItemDTO> getHistoryAll() {
        return generatedExamRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toHistoryItem)
                .toList();
    }

    @Transactional
    public GeneratedExamEditHistoryResponseDTO createEditHistory(Long examId,
                                                                 UUID userId,
                                                                 CreateGeneratedExamEditHistoryRequestDTO request) {
        GeneratedExam exam = generatedExamRepository.findWithLockById(examId)
                .orElseThrow(() -> new RuntimeException("Generated exam not found with id: " + examId));
        requireEditAccess(exam, userId);

        GeneratedExamEditHistory history = GeneratedExamEditHistory.builder()
                .generatedExam(exam)
                .editedAt(LocalDateTime.now())
                .action(request.getAction().trim())
                .content(request.getContent().trim())
                .editedBy(request.getEditedBy().trim())
                .build();
        return toEditHistoryResponse(generatedExamEditHistoryRepository.save(history));
    }

    @Transactional(readOnly = true)
    public List<GeneratedExamEditHistoryResponseDTO> getEditHistory(Long examId, UUID userId) {
        GeneratedExam exam = findExamOrThrow(examId);
        requireViewAccess(exam, userId);

        return generatedExamEditHistoryRepository.findByGeneratedExamIdOrderByEditedAtDescIdDesc(examId).stream()
                .map(this::toEditHistoryResponse)
                .toList();
    }

    @Transactional
    public void replaceQuestion(Long examId,
                                UUID userId,
                                Integer oldQuestionId,
                                QuestionResponseDTO replacementQuestion) {
        GeneratedExam exam = generatedExamRepository.findWithLockById(examId)
                .orElseThrow(() -> new RuntimeException("Generated exam not found with id: " + examId));
        requireEditAccess(exam, userId);
        QuestionReplacementMeta replacementMeta = deserializeReplacementMeta(exam.getQuestionReplacementMeta());
        if (replacementMeta.isLocked(oldQuestionId)) {
            lokiLoggerUtil.warn(GeneratedExamService.class,
                    "Attempted to replace a question that was already locked",
                    lokiLoggerUtil.context("examId", examId, "userId", userId, "oldQuestionId", oldQuestionId));
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question has already been replaced before and cannot be replaced again");
        }

        List<ExamResponseDTO> content = deserialize(exam.getGeneratedContent());
        ReplacementTarget target = findReplacementTarget(content, oldQuestionId);
        if (target == null) {
            lokiLoggerUtil.error(GeneratedExamService.class,
                    "Question replacement failed because original question was not found",
                    lokiLoggerUtil.context("examId", examId, "userId", userId, "oldQuestionId", oldQuestionId));
            throw new RuntimeException("Question not found in generated exam: " + oldQuestionId);
        }

        if (replacementMeta.isSlotReplaced(target.slotKey())) {
            lokiLoggerUtil.warn(GeneratedExamService.class,
                    "Attempted to replace an exam slot that was already replaced",
                    lokiLoggerUtil.context("examId", examId, "userId", userId, "oldQuestionId", oldQuestionId, "slotKey", target.slotKey()));
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question has already been replaced before and cannot be replaced again");
        }

        target.questions().set(target.questionIndex(), replacementQuestion);
        replacementMeta.lock(target.slotKey(), oldQuestionId, replacementQuestion != null ? replacementQuestion.getId() : null);
        exam.setGeneratedContent(serialize(content));
        exam.setQuestionReplacementMeta(serializeReplacementMeta(replacementMeta));
        generatedExamRepository.save(exam);
    }

    @Transactional
    public QuestionResponseDTO updateQuestion(Long examId,
                                              UUID userId,
                                              Integer questionId,
                                              UpdateGeneratedExamQuestionRequestDTO request) {
        GeneratedExam exam = generatedExamRepository.findWithLockById(examId)
                .orElseThrow(() -> new RuntimeException("Generated exam not found with id: " + examId));
        requireEditAccess(exam, userId);

        validateUpdateRequest(request);

        List<ExamResponseDTO> content = deserialize(exam.getGeneratedContent());
        ReplacementTarget target = findReplacementTarget(content, questionId);
        if (target == null || target.questions() == null || target.questionIndex() < 0) {
            throw new RuntimeException("Question not found in generated exam: " + questionId);
        }

        QuestionResponseDTO question = target.questions().get(target.questionIndex());
        if (question == null) {
            throw new RuntimeException("Question not found in generated exam: " + questionId);
        }

        applyQuestionUpdate(question, request);
        exam.setGeneratedContent(serialize(content));
        generatedExamRepository.save(exam);
        return question;
    }

    private String serialize(List<ExamResponseDTO> generatedContent) {
        try {
            return objectMapper.writeValueAsString(generatedContent);
        } catch (JsonProcessingException ex) {
            lokiLoggerUtil.error(GeneratedExamService.class,
                    "Could not serialize generated exam content",
                    ex);
            throw new RuntimeException("Could not serialize generated exam content", ex);
        }
    }

    private List<ExamResponseDTO> deserialize(String generatedContent) {
        try {
            return objectMapper.readValue(generatedContent, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            lokiLoggerUtil.error(GeneratedExamService.class,
                    "Could not deserialize generated exam content",
                    ex);
            throw new RuntimeException("Could not deserialize generated exam content", ex);
        }
    }

    private String serializeReplacementMeta(QuestionReplacementMeta replacementMeta) {
        try {
            return objectMapper.writeValueAsString(replacementMeta);
        } catch (JsonProcessingException ex) {
            lokiLoggerUtil.error(GeneratedExamService.class,
                    "Could not serialize generated exam replacement metadata",
                    ex);
            throw new RuntimeException("Could not serialize generated exam replacement metadata", ex);
        }
    }

    private QuestionReplacementMeta deserializeReplacementMeta(String replacementMeta) {
        if (replacementMeta == null || replacementMeta.isBlank()) {
            return new QuestionReplacementMeta();
        }

        try {
            QuestionReplacementMeta parsed = objectMapper.readValue(replacementMeta, QuestionReplacementMeta.class);
            return parsed != null ? parsed : new QuestionReplacementMeta();
        } catch (JsonProcessingException ex) {
            lokiLoggerUtil.error(GeneratedExamService.class,
                    "Could not deserialize generated exam replacement metadata",
                    ex);
            throw new RuntimeException("Could not deserialize generated exam replacement metadata", ex);
        }
    }

    private ReplacementTarget findReplacementTarget(List<ExamResponseDTO> content, Integer questionId) {
        for (int sectionIndex = 0; sectionIndex < content.size(); sectionIndex++) {
            ExamResponseDTO examResponse = content.get(sectionIndex);
            if (examResponse == null || examResponse.getQuestions() == null) {
                continue;
            }

            List<QuestionResponseDTO> questions = examResponse.getQuestions();
            for (int questionIndex = 0; questionIndex < questions.size(); questionIndex++) {
                QuestionResponseDTO current = questions.get(questionIndex);
                if (current != null && questionId.equals(current.getId())) {
                    return new ReplacementTarget(sectionIndex, questionIndex, questions);
                }
            }
        }

        return null;
    }

    private void validateUpdateRequest(UpdateGeneratedExamQuestionRequestDTO request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        boolean hasEditableField = request.getContent() != null
                || request.getOptionA() != null
                || request.getOptionB() != null
                || request.getOptionC() != null
                || request.getOptionD() != null
                || request.getCorrectOptionId() != null
                || request.getCorrectAnswerText() != null
                || request.getExplanation() != null;
        if (!hasEditableField) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No editable fields were provided");
        }
    }

    private void applyQuestionUpdate(QuestionResponseDTO question,
                                     UpdateGeneratedExamQuestionRequestDTO request) {
        if (request.getContent() != null) {
            question.setContent(request.getContent());
        }

        if (request.getExplanation() != null) {
            QuestionSolutionResponseDTO solution = ensureSolution(question);
            solution.setExplanation(request.getExplanation());
        }

        boolean hasMultipleChoiceUpdate = request.getOptionA() != null
                || request.getOptionB() != null
                || request.getOptionC() != null
                || request.getOptionD() != null
                || request.getCorrectOptionId() != null;
        if (hasMultipleChoiceUpdate) {
            applyMultipleChoiceUpdate(question, request);
        }

        if (request.getCorrectAnswerText() != null) {
            applyShortAnswerUpdate(question, request.getCorrectAnswerText());
        }
    }

    private void applyMultipleChoiceUpdate(QuestionResponseDTO question,
                                           UpdateGeneratedExamQuestionRequestDTO request) {
        if (!isMultipleChoice(question)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only multiple choice questions can update options or correct option");
        }

        List<QuestionOptionResponseDTO> options = ensureNormalizedMultipleChoiceOptions(question);
        updateOptionText(options, "A", request.getOptionA());
        updateOptionText(options, "B", request.getOptionB());
        updateOptionText(options, "C", request.getOptionC());
        updateOptionText(options, "D", request.getOptionD());

        if (request.getCorrectOptionId() != null) {
            String normalizedCorrectOptionId = normalizeOptionId(request.getCorrectOptionId());
            if (normalizedCorrectOptionId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Correct option id must not be blank");
            }
            if (findOption(options, normalizedCorrectOptionId) == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Correct option id must be one of A, B, C, D");
            }

            QuestionAnswerResponseDTO answer = ensureAnswer(question);
            answer.setCorrectOptionId(normalizedCorrectOptionId);
            answer.setDisplayAnswer(normalizedCorrectOptionId);
            answer.setAcceptedAnswers(List.of());
        }
    }

    private void applyShortAnswerUpdate(QuestionResponseDTO question, String correctAnswerText) {
        if (isMultipleChoice(question)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only short answer questions can update correct answer text");
        }

        QuestionAnswerResponseDTO answer = ensureAnswer(question);
        answer.setCorrectOptionId(null);
        answer.setDisplayAnswer(correctAnswerText);
        answer.setAcceptedAnswers(isBlank(correctAnswerText) ? List.of() : List.of(correctAnswerText));

        QuestionSolutionResponseDTO solution = ensureSolution(question);
        solution.setFinalAnswerText(correctAnswerText);
    }

    private boolean isMultipleChoice(QuestionResponseDTO question) {
        if (question == null) {
            return false;
        }

        String answerType = question.getAnswer() != null ? question.getAnswer().getAnswerType() : null;
        String questionType = question.getQuestionType();
        return "multiple_choice".equalsIgnoreCase(answerType)
                || "multiple_choice".equalsIgnoreCase(questionType);
    }

    private List<QuestionOptionResponseDTO> ensureNormalizedMultipleChoiceOptions(QuestionResponseDTO question) {
        List<QuestionOptionResponseDTO> existingOptions = question.getOptions();
        if (existingOptions == null || existingOptions.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Multiple choice question does not contain answer options");
        }

        List<QuestionOptionResponseDTO> normalized = existingOptions.stream()
                .filter(java.util.Objects::nonNull)
                .peek(option -> {
                    String normalizedId = normalizeOptionId(option.getOptionId() != null ? option.getOptionId() : option.getLabel());
                    option.setOptionId(normalizedId);
                    option.setLabel(normalizedId);
                })
                .sorted(Comparator.comparing(option -> option.getOptionId() == null ? "" : option.getOptionId()))
                .toList();

        if (normalized.size() < 4
                || findOption(normalized, "A") == null
                || findOption(normalized, "B") == null
                || findOption(normalized, "C") == null
                || findOption(normalized, "D") == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Multiple choice question must contain 4 options A, B, C, D");
        }

        question.setOptions(new ArrayList<>(normalized));
        return question.getOptions();
    }

    private void updateOptionText(List<QuestionOptionResponseDTO> options, String optionId, String newText) {
        if (newText == null) {
            return;
        }

        QuestionOptionResponseDTO option = findOption(options, optionId);
        if (option == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question is missing option " + optionId);
        }
        option.setText(newText);
    }

    private QuestionOptionResponseDTO findOption(List<QuestionOptionResponseDTO> options, String optionId) {
        if (options == null || optionId == null) {
            return null;
        }

        return options.stream()
                .filter(option -> option != null)
                .filter(option -> optionId.equalsIgnoreCase(option.getOptionId()))
                .findFirst()
                .orElse(null);
    }

    private QuestionAnswerResponseDTO ensureAnswer(QuestionResponseDTO question) {
        if (question.getAnswer() == null) {
            question.setAnswer(QuestionAnswerResponseDTO.builder().build());
        }
        return question.getAnswer();
    }

    private QuestionSolutionResponseDTO ensureSolution(QuestionResponseDTO question) {
        if (question.getSolution() == null) {
            question.setSolution(QuestionSolutionResponseDTO.builder().build());
        }
        return question.getSolution();
    }

    private String normalizeOptionId(String optionId) {
        if (optionId == null || optionId.isBlank()) {
            return null;
        }
        return optionId.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private GeneratedExam findExamOrThrow(Long examId) {
        return generatedExamRepository.findById(examId)
                .orElseThrow(() -> new RuntimeException("Generated exam not found with id: " + examId));
    }

    private GeneratedExamPermission resolvePermission(GeneratedExam exam, UUID userId) {
        if (exam == null) {
            return GeneratedExamPermission.NO_ACCESS;
        }

        if (userId != null && userId.equals(exam.getUserId())) {
            return GeneratedExamPermission.EDIT;
        }

        GeneratedExamAccessMode accessMode = exam.getAccessMode();
        if (accessMode == null) {
            accessMode = GeneratedExamAccessMode.PRIVATE;
        }

        return switch (accessMode) {
            case PUBLIC_EDIT -> GeneratedExamPermission.EDIT;
            case PUBLIC_VIEW -> GeneratedExamPermission.VIEW_ONLY;
            case PRIVATE -> GeneratedExamPermission.NO_ACCESS;
        };
    }

    private void requireViewAccess(GeneratedExam exam, UUID userId) {
        GeneratedExamPermission permission = resolvePermission(exam, userId);
        if (permission == GeneratedExamPermission.NO_ACCESS) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this generated exam");
        }
    }

    private void requireEditAccess(GeneratedExam exam, UUID userId) {
        GeneratedExamPermission permission = resolvePermission(exam, userId);
        if (permission != GeneratedExamPermission.EDIT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have edit access to this generated exam");
        }
    }

    private GeneratedExamAccessPermissionResponseDTO toAccessPermissionResponse(GeneratedExam exam,
                                                                                GeneratedExamPermission permission) {
        return GeneratedExamAccessPermissionResponseDTO.builder()
                .examId(exam.getId())
                .permission(permission)
                .accessMode(exam.getAccessMode() != null ? exam.getAccessMode() : GeneratedExamAccessMode.PRIVATE)
                .build();
    }

    private GeneratedExamHistoryItemDTO toHistoryItem(GeneratedExam exam) {
        List<ExamResponseDTO> content = deserialize(exam.getGeneratedContent());
        int questionCount = content.stream()
                .map(ExamResponseDTO::getQuestions)
                .filter(java.util.Objects::nonNull)
                .mapToInt(List::size)
                .sum();
        int stimulusCount = content.stream()
                .map(ExamResponseDTO::getStimuli)
                .filter(java.util.Objects::nonNull)
                .mapToInt(List::size)
                .sum();
        List<String> subjects = extractSubjects(content);

        return GeneratedExamHistoryItemDTO.builder()
                .id(exam.getId())
                .userId(exam.getUserId())
                .examName(exam.getExamName())
                .leafUsed(exam.getLeafUsed())
                .examType(exam.getExamType())
                .examSubType(exam.getExamSubType())
                .jobId(exam.getJobId())
                .createdAt(exam.getCreatedAt())
                .questionCount(questionCount)
                .stimulusCount(stimulusCount)
                .subjects(subjects)
                .build();
    }

    private GeneratedExamEditHistoryResponseDTO toEditHistoryResponse(GeneratedExamEditHistory history) {
        return GeneratedExamEditHistoryResponseDTO.builder()
                .id(history.getId())
                .examId(history.getGeneratedExam().getId())
                .editedAt(history.getEditedAt())
                .action(history.getAction())
                .content(history.getContent())
                .editedBy(history.getEditedBy())
                .build();
    }

    private List<String> extractSubjects(List<ExamResponseDTO> content) {
        LinkedHashSet<String> subjectSet = new LinkedHashSet<>();

        for (ExamResponseDTO examResponse : content) {
            if (examResponse == null) {
                continue;
            }

            if (examResponse.getQuestions() != null) {
                examResponse.getQuestions().stream()
                        .map(QuestionResponseDTO::getSubject)
                        .filter(java.util.Objects::nonNull)
                        .map(String::trim)
                        .filter(value -> !value.isEmpty())
                        .forEach(subjectSet::add);
            }

            if (examResponse.getStimuli() != null) {
                examResponse.getStimuli().stream()
                        .map(vn.eduone.examgeneration.dto.response.StimulusResponseDTO::getSubject)
                        .filter(java.util.Objects::nonNull)
                        .map(String::trim)
                        .filter(value -> !value.isEmpty())
                        .forEach(subjectSet::add);
            }
        }

        return new ArrayList<>(subjectSet);
    }

    private List<ExamResponseDTO> applyResponseVisibilityRules(List<ExamResponseDTO> content,
                                                               Boolean isGenerateDetailedSolution,
                                                               Boolean isGenerateImage) {
        if (content == null) {
            return new ArrayList<>();
        }

        boolean hideDetailedSolution = Boolean.FALSE.equals(isGenerateDetailedSolution);
        if (!hideDetailedSolution) {
            return content;
        }

        for (ExamResponseDTO examResponse : content) {
            if (examResponse == null) {
                continue;
            }

            if (examResponse.getQuestions() == null) {
                continue;
            }

            for (QuestionResponseDTO question : examResponse.getQuestions()) {
                if (question == null) {
                    continue;
                }

                if (hideDetailedSolution && question.getSolution() != null) {
                    question.getSolution().setExplanation("");
                }
            }
        }
        return content;
    }

    private record ReplacementTarget(int sectionIndex, int questionIndex, List<QuestionResponseDTO> questions) {
        private String slotKey() {
            return sectionIndex + ":" + questionIndex;
        }
    }

    private static class QuestionReplacementMeta {
        private Set<String> replacedSlots = new LinkedHashSet<>();
        private Set<Integer> lockedQuestionIds = new LinkedHashSet<>();

        public Set<String> getReplacedSlots() {
            return replacedSlots;
        }

        public void setReplacedSlots(Set<String> replacedSlots) {
            this.replacedSlots = replacedSlots != null ? new LinkedHashSet<>(replacedSlots) : new LinkedHashSet<>();
        }

        public Set<Integer> getLockedQuestionIds() {
            return lockedQuestionIds;
        }

        public void setLockedQuestionIds(Set<Integer> lockedQuestionIds) {
            this.lockedQuestionIds = lockedQuestionIds != null ? new LinkedHashSet<>(lockedQuestionIds) : new LinkedHashSet<>();
        }

        public boolean isLocked(Integer questionId) {
            return questionId != null && lockedQuestionIds.contains(questionId);
        }

        public boolean isSlotReplaced(String slotKey) {
            return replacedSlots.contains(slotKey);
        }

        public void lock(String slotKey, Integer oldQuestionId, Integer replacementQuestionId) {
            replacedSlots.add(slotKey);
            if (oldQuestionId != null) {
                lockedQuestionIds.add(oldQuestionId);
            }
            if (replacementQuestionId != null) {
                lockedQuestionIds.add(replacementQuestionId);
            }
        }
    }
}
