package vn.eduone.lesson.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.lesson.dto.QuizImportRequestDTO;
import vn.eduone.lesson.entity.SectionQuestion;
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

    private void requireSection(UUID sectionId) {
        if (!sectionRepository.existsById(sectionId)) {
            throw new EntityNotFoundException("Section not found: " + sectionId);
        }
    }
}
