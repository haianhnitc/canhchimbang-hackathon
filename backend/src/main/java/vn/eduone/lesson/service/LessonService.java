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
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LessonService {

    private final LessonRepository lessonRepository;
    private final SectionRepository sectionRepository;
    private final SectionService sectionService;

    public Lesson create(LessonRequestDTO dto) {
        return lessonRepository.save(Lesson.builder()
                .title(dto.getTitle())
                .orderIndex(lessonRepository.findMaxOrderIndex() + 1)
                .build());
    }

    public Lesson getOrThrow(UUID id) {
        return lessonRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lesson not found: " + id));
    }

    /**
     * All lessons, each with its ordered sections (resolved video/slide URLs +
     * quiz). Runs a flat 4 queries total (lessons, sections, quiz, assets) no
     * matter how many lessons/sections there are — no N+1.
     */
    public List<LessonResponseDTO> list() {
        List<Lesson> lessons = lessonRepository.findAllByOrderByOrderIndexAsc();
        if (lessons.isEmpty()) {
            return List.of();
        }

        List<UUID> lessonIds = lessons.stream().map(Lesson::getId).toList();
        List<Section> sections = sectionRepository.findByLessonIdInOrderByOrderIndexAsc(lessonIds);
        Map<UUID, List<SectionResponseDTO>> sectionsByLesson =
                sectionService.groupDetailDTOsByLesson(sections);

        return lessons.stream()
                .map(lesson -> {
                    LessonResponseDTO dto = LessonResponseDTO.from(lesson);
                    dto.setSections(sectionsByLesson.getOrDefault(lesson.getId(), List.of()));
                    return dto;
                })
                .toList();
    }

    /**
     * Delete the lesson and everything under it, innermost first: each section's
     * quiz + generated assets, then the sections, then the lesson.
     */
    @Transactional
    public void delete(UUID id) {
        Lesson lesson = getOrThrow(id);
        for (Section s : sectionRepository.findByLessonIdOrderByOrderIndexAsc(id)) {
            sectionService.delete(s.getId());
        }
        lessonRepository.delete(lesson);
    }
}
