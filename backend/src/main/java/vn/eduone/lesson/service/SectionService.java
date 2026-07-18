package vn.eduone.lesson.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.asset.entity.GeneratedAsset;
import vn.eduone.asset.repository.GeneratedAssetRepository;
import vn.eduone.lesson.dto.SectionQuestionResponseDTO;
import vn.eduone.lesson.dto.SectionRequestDTO;
import vn.eduone.lesson.dto.SectionResponseDTO;
import vn.eduone.lesson.entity.Section;
import vn.eduone.lesson.entity.SectionQuestion;
import vn.eduone.lesson.repository.LessonRepository;
import vn.eduone.lesson.repository.SectionQuestionRepository;
import vn.eduone.lesson.repository.SectionRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class SectionService {

    private final SectionRepository sectionRepository;
    private final LessonRepository lessonRepository;
    private final SectionQuestionRepository questionRepository;
    private final GeneratedAssetRepository assetRepository;

    public Section create(UUID lessonId, SectionRequestDTO dto) {
        if (!lessonRepository.existsById(lessonId)) {
            throw new EntityNotFoundException("Lesson not found: " + lessonId);
        }
        return sectionRepository.save(Section.builder()
                .lessonId(lessonId)
                .title(dto.getTitle())
                .summary(dto.getSummary())
                .content(dto.getContent())
                .orderIndex(sectionRepository.findMaxOrderIndex(lessonId) + 1)
                .build());
    }

    public Section getOrThrow(UUID id) {
        return sectionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Section not found: " + id));
    }

    /** Sections of a lesson, each with resolved video/slide URLs + quiz (batched, no N+1). */
    public List<SectionResponseDTO> listByLesson(UUID lessonId) {
        return buildDetailDTOs(sectionRepository.findByLessonIdOrderByOrderIndexAsc(lessonId));
    }

    /**
     * Delete a section and everything that hangs off it, innermost first so no
     * dangling rows are left: quiz questions → its generated video/slide assets
     * → the section itself.
     */
    @Transactional
    public void delete(UUID id) {
        Section s = getOrThrow(id);
        questionRepository.deleteBySectionId(id);
        deleteAssets(s);
        sectionRepository.delete(s);
    }

    /** Delete the generated_assets rows this section points to (video/slide). */
    private void deleteAssets(Section s) {
        List<UUID> assetIds = Stream.of(s.getVideoAssetId(), s.getSlideAssetId())
                .filter(Objects::nonNull)
                .toList();
        if (!assetIds.isEmpty()) {
            assetRepository.deleteAllById(assetIds);
        }
    }

    /**
     * Full section view (video/slide URLs + quiz) for a single section. Backed by
     * the same batched loader so a lone section costs at most 2 child queries.
     */
    public SectionResponseDTO toDetailDTO(Section s) {
        return buildDetailDTOs(List.of(s)).get(0);
    }

    /**
     * Batch-build section DTOs: resolves all quiz + asset URLs for the whole list
     * with two IN queries total, regardless of how many sections there are.
     */
    public List<SectionResponseDTO> buildDetailDTOs(List<Section> sections) {
        if (sections.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<SectionQuestionResponseDTO>> quizBySection = loadQuiz(sections);
        Map<UUID, String> urlByAssetId = loadAssetUrls(sections);
        return sections.stream()
                .map(s -> assemble(s, quizBySection, urlByAssetId))
                .toList();
    }

    /** Same as {@link #buildDetailDTOs} but grouped by lessonId (for the lessons list). */
    public Map<UUID, List<SectionResponseDTO>> groupDetailDTOsByLesson(List<Section> sections) {
        if (sections.isEmpty()) {
            return Map.of();
        }
        Map<UUID, List<SectionQuestionResponseDTO>> quizBySection = loadQuiz(sections);
        Map<UUID, String> urlByAssetId = loadAssetUrls(sections);

        Map<UUID, List<SectionResponseDTO>> byLesson = new LinkedHashMap<>();
        for (Section s : sections) {
            byLesson.computeIfAbsent(s.getLessonId(), k -> new ArrayList<>())
                    .add(assemble(s, quizBySection, urlByAssetId));
        }
        return byLesson;
    }

    private SectionResponseDTO assemble(Section s,
                                        Map<UUID, List<SectionQuestionResponseDTO>> quizBySection,
                                        Map<UUID, String> urlByAssetId) {
        SectionResponseDTO dto = SectionResponseDTO.from(s);
        dto.setVideoUrl(s.getVideoAssetId() == null ? null : urlByAssetId.get(s.getVideoAssetId()));
        dto.setSlideUrl(s.getSlideAssetId() == null ? null : urlByAssetId.get(s.getSlideAssetId()));
        dto.setQuiz(quizBySection.getOrDefault(s.getId(), List.of()));
        return dto;
    }

    /** One IN query for all questions, grouped by section (encounter order = order_index asc). */
    private Map<UUID, List<SectionQuestionResponseDTO>> loadQuiz(List<Section> sections) {
        List<UUID> sectionIds = sections.stream().map(Section::getId).toList();
        return questionRepository.findBySectionIdInOrderByOrderIndexAsc(sectionIds).stream()
                .collect(Collectors.groupingBy(
                        SectionQuestion::getSectionId,
                        LinkedHashMap::new,
                        Collectors.mapping(SectionQuestionResponseDTO::from, Collectors.toList())));
    }

    /** One IN query for all referenced video/slide assets, mapped id → public URL. */
    private Map<UUID, String> loadAssetUrls(List<Section> sections) {
        Set<UUID> assetIds = new HashSet<>();
        for (Section s : sections) {
            if (s.getVideoAssetId() != null) assetIds.add(s.getVideoAssetId());
            if (s.getSlideAssetId() != null) assetIds.add(s.getSlideAssetId());
        }
        if (assetIds.isEmpty()) {
            return Map.of();
        }
        return assetRepository.findAllById(assetIds).stream()
                .filter(a -> a.getUrl() != null)
                .collect(Collectors.toMap(GeneratedAsset::getId, GeneratedAsset::getUrl));
    }
}
