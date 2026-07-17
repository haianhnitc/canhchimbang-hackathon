package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.dto.response.QuestionAnswerResponseDTO;
import vn.eduone.examgeneration.dto.response.QuestionMetadataResponseDTO;
import vn.eduone.examgeneration.dto.response.QuestionOptionResponseDTO;
import vn.eduone.examgeneration.dto.response.QuestionResponseDTO;
import vn.eduone.examgeneration.dto.response.QuestionSolutionResponseDTO;
import vn.eduone.examgeneration.entity.Question;
import vn.eduone.examgeneration.entity.QuestionOption;
import vn.eduone.examgeneration.repository.QuestionOptionRepository;
import vn.eduone.examgeneration.repository.QuestionRepository;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final QuestionOptionRepository questionOptionRepository;

    @Transactional(readOnly = true)
    public List<Question> findAll() {
        return questionRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Question findById(Integer id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Question> findBySubject(String subject) {
        return questionRepository.findBySubject(subject);
    }

    @Transactional(readOnly = true)
    public List<Question> findBySubjectAndType(String subject, String questionType) {
        return questionRepository.findBySubjectAndQuestionType(subject, questionType);
    }

    @Transactional(readOnly = true)
    public List<Question> findByStimulusId(String stimulusId) {
        return questionRepository.findByStimulusId(stimulusId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Question save(Question question) {
        return questionRepository.save(question);
    }

    @Transactional
    public Question update(Integer id, Question updated) {
        Question existing = findById(id);
        existing.setSubject(updated.getSubject());
        existing.setQuestionType(updated.getQuestionType());
        existing.setContent(updated.getContent());
        existing.setFigureContent(updated.getFigureContent());
        existing.setTableContent(updated.getTableContent());
        existing.setAnswer(updated.getAnswer());
        existing.setSolution(updated.getSolution());
        existing.setMetadata(updated.getMetadata());
        return questionRepository.save(existing);
    }

    @Transactional
    public void deleteById(Integer id) {
        findById(id);
        questionRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<QuestionOption> findOptionsByQuestionId(Integer questionId) {
        return questionOptionRepository.findByQuestionId(questionId);
    }

    @Transactional
    public QuestionOption saveOption(QuestionOption option) {
        return questionOptionRepository.save(option);
    }

    @Transactional(readOnly = true)
    public List<QuestionResponseDTO> findRandomByExamSectionCode(String examSectionCode,
                                                                 String questionType,
                                                                 int amount,
                                                                 List<String> blacklist) {
        if (amount <= 0
                || examSectionCode == null
                || examSectionCode.isBlank()
                || questionType == null
                || questionType.isBlank()) {
            return List.of();
        }

        Set<Integer> blacklistIds = parseBlacklistIds(blacklist);
        List<Question> candidates = questionRepository.findAll().stream()
                .filter(question -> question != null && question.getId() != null)
                .filter(question -> !blacklistIds.contains(question.getId()))
                .filter(question -> matchesExamSection(question, examSectionCode))
                .filter(question -> matchesQuestionType(question, questionType))
                .collect(Collectors.toList());

        if (candidates.size() < amount) {
            return List.of();
        }

        Collections.shuffle(candidates);
        return candidates.stream()
                .limit(amount)
                .map(this::toQuestionResponseDTO)
                .collect(Collectors.toList());
    }

    private Set<Integer> parseBlacklistIds(List<String> blacklist) {
        if (blacklist == null || blacklist.isEmpty()) {
            return Set.of();
        }

        Set<Integer> ids = new HashSet<>();
        for (String rawValue : blacklist) {
            if (rawValue == null) {
                continue;
            }

            try {
                ids.add(Integer.parseInt(rawValue.trim()));
            } catch (NumberFormatException ignored) {
                // Ignore invalid IDs in blacklist.
            }
        }
        return ids;
    }

    private boolean matchesExamSection(Question question, String examSectionCode) {
        String normalizedCode = normalizeCode(examSectionCode);
        String metadataCode = normalizeCode(
                question.getMetadata() != null && question.getMetadata().getExamSectionId() != null
                        ? String.valueOf(question.getMetadata().getExamSectionId())
                        : null);
        String subject = normalizeCode(question.getSubject());

        if (!metadataCode.isBlank() && metadataCode.equals(normalizedCode)) {
            return true;
        }
        if (!subject.isBlank() && subject.equals(normalizedCode)) {
            return true;
        }

        return switch (normalizedCode) {
            case "MATH" -> subject.contains("TOAN") || subject.contains("MATH");
            case "LITERATURE" -> subject.contains("VAN")
                    || subject.contains("NGU")
                    || subject.contains("LITERATURE");
            case "ENGLISH" -> subject.contains("ANH") || subject.contains("ENGLISH");
            case "SCIENCE" -> subject.contains("PHYSICS")
                    || subject.contains("CHEMISTRY")
                    || subject.contains("BIOLOGY")
                    || subject.contains("HISTORY")
                    || subject.contains("GEOGRAPHY")
                    || subject.contains("VAT")
                    || subject.contains("HOA")
                    || subject.contains("SINH")
                    || subject.contains("LICH")
                    || subject.contains("DIA");
            default -> false;
        };
    }

    private String normalizeCode(String value) {
        if (value == null) {
            return "";
        }

        return value.trim().toUpperCase(Locale.ROOT);
    }

    private boolean matchesQuestionType(Question question, String questionType) {
        return normalizeCode(question.getQuestionType()).equals(normalizeCode(questionType));
    }

    private QuestionResponseDTO toQuestionResponseDTO(Question question) {
        List<QuestionOptionResponseDTO> options = question.getOptions() == null
                ? List.of()
                : question.getOptions().stream()
                .map(option -> QuestionOptionResponseDTO.builder()
                        .optionId(option.getOptionId())
                        .label(option.getLabel())
                        .text(option.getText())
                        .build())
                .collect(Collectors.toList());

        QuestionAnswerResponseDTO answer = question.getAnswer() == null
                ? null
                : QuestionAnswerResponseDTO.builder()
                .answerType(question.getAnswer().getAnswerType())
                .correctOptionId(question.getAnswer().getCorrectOptionId())
                .acceptedAnswers(question.getAnswer().getAcceptedAnswers())
                .displayAnswer(question.getAnswer().getDisplayAnswer())
                .build();

        QuestionSolutionResponseDTO solution = question.getSolution() == null
                ? null
                : QuestionSolutionResponseDTO.builder()
                .explanation(question.getSolution().getExplanation())
                .finalAnswerText(question.getSolution().getFinalAnswerText())
                .build();

        QuestionMetadataResponseDTO metadata = question.getMetadata() == null
                ? null
                : QuestionMetadataResponseDTO.builder()
                .examSectionId(question.getMetadata().getExamSectionId())
                .grade(question.getMetadata().getGrade())
                .chapter(question.getMetadata().getChapter())
                .difficultyLevel(question.getMetadata().getDifficultyLevel())
                .assessmentTarget(question.getMetadata().getAssessmentTarget())
                .tags(question.getMetadata().getTags())
                .build();

        return QuestionResponseDTO.builder()
                .id(question.getId())
                .subject(question.getSubject())
                .questionType(question.getQuestionType())
                .stimulusId(question.getStimulus() != null ? question.getStimulus().getId() : null)
                .content(question.getContent())
                .figureContent(question.getFigureContent())
                .tableContent(question.getTableContent())
                .options(options)
                .answer(answer)
                .solution(solution)
                .metadata(metadata)
                .build();
    }
}
