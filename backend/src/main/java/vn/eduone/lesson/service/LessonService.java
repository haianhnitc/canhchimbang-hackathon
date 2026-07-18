package vn.eduone.lesson.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.lesson.dto.LessonRequestDTO;
import vn.eduone.lesson.dto.LessonResponseDTO;
import vn.eduone.lesson.dto.SectionResponseDTO;
import vn.eduone.lesson.entity.Lesson;
import vn.eduone.lesson.entity.Section;
import vn.eduone.lesson.repository.LessonRepository;
import vn.eduone.lesson.repository.SectionRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LessonService {

    private final LessonRepository lessonRepository;
    private final SectionRepository sectionRepository;
    private final SectionService sectionService;

    public Lesson create(LessonRequestDTO dto) {
        return lessonRepository.save(Lesson.builder()
                .courseId(dto.getCourseId())
                .title(dto.getTitle())
                .orderIndex(dto.getOrderIndex())
                .build());
    }

    public List<Lesson> list() {
        return lessonRepository.findAllByOrderByOrderIndexAsc();
    }

    public Lesson getOrThrow(UUID id) {
        return lessonRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lesson not found: " + id));
    }

    /** Lesson with its ordered sections (each with resolved video/slide URLs + quiz). */
    public LessonResponseDTO getDetail(UUID id) {
        Lesson lesson = getOrThrow(id);
        LessonResponseDTO dto = LessonResponseDTO.from(lesson);
        List<SectionResponseDTO> sections = sectionRepository
                .findByLessonIdOrderByOrderIndexAsc(id)
                .stream()
                .map(sectionService::toDetailDTO)
                .toList();
        dto.setSections(sections);
        return dto;
    }

    public Lesson update(UUID id, LessonRequestDTO dto) {
        Lesson lesson = getOrThrow(id);
        lesson.setCourseId(dto.getCourseId());
        lesson.setTitle(dto.getTitle());
        lesson.setOrderIndex(dto.getOrderIndex());
        return lessonRepository.save(lesson);
    }

    /** Delete the lesson and all its sections (and their questions). */
    @Transactional
    public void delete(UUID id) {
        Lesson lesson = getOrThrow(id);
        for (Section s : sectionRepository.findByLessonIdOrderByOrderIndexAsc(id)) {
            sectionService.delete(s.getId());
        }
        lessonRepository.delete(lesson);
    }
}
