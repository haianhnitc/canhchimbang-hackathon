package vn.eduone.lesson.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.eduone.lesson.dto.GenerateQuizRequestDTO;
import vn.eduone.lesson.dto.QuizImportRequestDTO;
import vn.eduone.lesson.entity.Section;
import vn.eduone.lesson.entity.SectionQuestion;
import vn.eduone.lesson.quizgenerator.QuizGeneratorClient;
import vn.eduone.lesson.quizgenerator.QuizGeneratorModels.GenerateRequest;
import vn.eduone.lesson.repository.SectionQuestionRepository;
import vn.eduone.lesson.repository.SectionRepository;
import vn.eduone.lesson.service.QuizTextParser.ParsedQuestion;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SectionQuestionService {

    private final SectionQuestionRepository questionRepository;
    private final SectionRepository sectionRepository;
    private final QuizTextParser quizTextParser;
    private final QuizGeneratorClient quizGeneratorClient;

    public List<SectionQuestion> listBySection(UUID sectionId) {
        requireSection(sectionId);
        return questionRepository.findBySectionIdOrderByOrderIndexAsc(sectionId);
    }

    /** Remove all quiz questions of a section (e.g. to regenerate from scratch). */
    @Transactional
    public void deleteAllForSection(UUID sectionId) {
        requireSection(sectionId);
        questionRepository.deleteBySectionId(sectionId);
    }

    /**
     * One-click generation: ask the AI to create a quiz for the section, parse
     * its output, and replace the section's existing questions.
     *
     * The AI call is slow, so this method is intentionally NOT @Transactional —
     * we don't hold a DB connection across it. The AI output is parsed BEFORE any
     * delete, so a bad/empty response leaves the section's current quiz untouched.
     * The topic is derived from the section title; the content (prefer) or summary
     * is folded into the requirement so the AI steers toward its content.
     */
    public List<SectionQuestion> generateForSection(UUID sectionId, GenerateQuizRequestDTO request) {
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Section not found: " + sectionId));

        String topic = section.getTitle();
        if (topic == null || topic.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Section " + sectionId + " has no title to generate a quiz from");
        }

        validateDifficultySplit(request);

        GenerateRequest aiRequest = GenerateRequest.builder()
                .topic(topic)
                .numQuestions(request.getNumQuestions())
                .easy(request.getEasy())
                .medium(request.getMedium())
                .hard(request.getHard())
                // section_questions stores plain A–D MCQs only — no figure/table content.
                .figure(0)
                .table(0)
                .requirement(buildRequirement(section, request.getRequirement()))
                .build();

        String rawText = quizGeneratorClient.generate(aiRequest);

        List<ParsedQuestion> parsed = quizTextParser.parse(rawText);
        if (parsed.isEmpty()) {
            // Successful HTTP call but the AI's output wasn't parseable into
            // #Question/#Option/#Answer blocks — an upstream/content issue.
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "AI quiz output could not be parsed into questions");
        }

        return replaceQuestions(sectionId, parsed);
    }

    /**
     * If any difficulty count is given, they must all be treated as a full split
     * summing to numQuestions (the AI enforces this too, but catching it here
     * returns a clean 400 instead of surfacing the AI's error as a 500).
     * When all three are null the AI distributes evenly — that's allowed.
     */
    private void validateDifficultySplit(GenerateQuizRequestDTO request) {
        Integer easy = request.getEasy();
        Integer medium = request.getMedium();
        Integer hard = request.getHard();
        if (easy == null && medium == null && hard == null) {
            return;
        }
        int sum = (easy == null ? 0 : easy) + (medium == null ? 0 : medium) + (hard == null ? 0 : hard);
        if (sum != request.getNumQuestions()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "easy + medium + hard (" + sum + ") must equal numQuestions (" + request.getNumQuestions() + ")");
        }
    }

    /** Combine the section content (prefer) or summary with any user requirement. */
    private String buildRequirement(Section section, String userRequirement) {
        String material = firstNonBlank(section.getContent(), section.getSummary());
        StringBuilder sb = new StringBuilder();
        if (material != null && !material.isBlank()) {
            sb.append("Bám sát nội dung bài học sau: ").append(material.strip());
        }
        if (userRequirement != null && !userRequirement.isBlank()) {
            if (sb.length() > 0) sb.append("\n");
            sb.append(userRequirement.strip());
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    /**
     * Replace a section's questions with the parsed set, preserving order. Not
     * @Transactional: it's called both from within this bean (generateForSection,
     * where a self-invoked @Transactional would be bypassed anyway) and from the
     * @Transactional importFromRaw, whose outer transaction already covers it.
     */
    public List<SectionQuestion> replaceQuestions(UUID sectionId, List<ParsedQuestion> parsed) {
        questionRepository.deleteBySectionId(sectionId);

        List<SectionQuestion> toSave = new java.util.ArrayList<>();
        int order = 0;
        for (ParsedQuestion p : parsed) {
            toSave.add(SectionQuestion.builder()
                    .sectionId(sectionId)
                    .question(p.question())
                    .options(p.options())
                    .answer(p.answer())
                    .orderIndex(order++)   // preserve the AI's question sequence
                    .build());
        }
        return questionRepository.saveAll(toSave);
    }

    /**
     * Parse the raw AI quiz text into questions for a section, replacing any
     * questions the section already had.
     */
    @Transactional
    public List<SectionQuestion> importFromRaw(UUID sectionId, QuizImportRequestDTO request) {
        requireSection(sectionId);

        // Parse before deleting: if the text yields nothing (malformed AI output),
        // fail loudly and keep the section's existing quiz untouched.
        List<ParsedQuestion> parsed = quizTextParser.parse(request.getRawText());
        if (parsed.isEmpty()) {
            throw new IllegalArgumentException("No questions could be parsed from the provided text");
        }
        return replaceQuestions(sectionId, parsed);
    }

    private void requireSection(UUID sectionId) {
        if (!sectionRepository.existsById(sectionId)) {
            throw new EntityNotFoundException("Section not found: " + sectionId);
        }
    }
}
