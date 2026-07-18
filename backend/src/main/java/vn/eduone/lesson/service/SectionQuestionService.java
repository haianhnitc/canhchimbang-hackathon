package vn.eduone.lesson.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.lesson.dto.QuizImportRequestDTO;
import vn.eduone.lesson.dto.SectionQuestionRequestDTO;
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
        return questionRepository.findBySectionIdOrderByOrderIndexAsc(sectionId);
    }

    public SectionQuestion create(SectionQuestionRequestDTO dto) {
        requireSection(dto.getSectionId());
        return questionRepository.save(SectionQuestion.builder()
                .sectionId(dto.getSectionId())
                .question(dto.getQuestion())
                .options(dto.getOptions())
                .answer(dto.getAnswer())
                .orderIndex(dto.getOrderIndex())
                .build());
    }

    public SectionQuestion update(UUID id, SectionQuestionRequestDTO dto) {
        SectionQuestion q = getOrThrow(id);
        q.setQuestion(dto.getQuestion());
        q.setOptions(dto.getOptions());
        q.setAnswer(dto.getAnswer());
        q.setOrderIndex(dto.getOrderIndex());
        return questionRepository.save(q);
    }

    public void delete(UUID id) {
        questionRepository.delete(getOrThrow(id));
    }

    /**
     * Parse the raw AI quiz text into questions for a section. Replaces the
     * section's existing questions unless the request asks to append.
     */
    @Transactional
    public List<SectionQuestion> importFromRaw(QuizImportRequestDTO request) {
        requireSection(request.getSectionId());

        if (request.isReplaceExisting()) {
            questionRepository.deleteBySectionId(request.getSectionId());
        }

        List<ParsedQuestion> parsed = quizTextParser.parse(request.getRawText());
        int order = request.isReplaceExisting()
                ? 0
                : questionRepository.findBySectionIdOrderByOrderIndexAsc(request.getSectionId()).size();

        List<SectionQuestion> toSave = new java.util.ArrayList<>();
        for (ParsedQuestion p : parsed) {
            toSave.add(SectionQuestion.builder()
                    .sectionId(request.getSectionId())
                    .question(p.question())
                    .options(p.options())
                    .answer(p.answer())
                    .orderIndex(order++)
                    .build());
        }
        return questionRepository.saveAll(toSave);
    }

    private SectionQuestion getOrThrow(UUID id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Question not found: " + id));
    }

    private void requireSection(UUID sectionId) {
        if (!sectionRepository.existsById(sectionId)) {
            throw new EntityNotFoundException("Section not found: " + sectionId);
        }
    }
}
