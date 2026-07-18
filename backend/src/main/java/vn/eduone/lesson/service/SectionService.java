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
import vn.eduone.lesson.repository.LessonRepository;
import vn.eduone.lesson.repository.SectionQuestionRepository;
import vn.eduone.lesson.repository.SectionRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SectionService {

    private final SectionRepository sectionRepository;
    private final LessonRepository lessonRepository;
    private final SectionQuestionRepository questionRepository;
    private final GeneratedAssetRepository assetRepository;

    public Section create(SectionRequestDTO dto) {
        if (!lessonRepository.existsById(dto.getLessonId())) {
            throw new EntityNotFoundException("Lesson not found: " + dto.getLessonId());
        }
        return sectionRepository.save(Section.builder()
                .lessonId(dto.getLessonId())
                .title(dto.getTitle())
                .summary(dto.getSummary())
                .content(dto.getContent())
                .orderIndex(dto.getOrderIndex())
                .build());
    }

    public Section getOrThrow(UUID id) {
        return sectionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Section not found: " + id));
    }

    public List<Section> listByLesson(UUID lessonId) {
        return sectionRepository.findByLessonIdOrderByOrderIndexAsc(lessonId);
    }

    public Section update(UUID id, SectionRequestDTO dto) {
        Section s = getOrThrow(id);
        s.setTitle(dto.getTitle());
        s.setSummary(dto.getSummary());
        s.setContent(dto.getContent());
        s.setOrderIndex(dto.getOrderIndex());
        return sectionRepository.save(s);
    }

    @Transactional
    public void delete(UUID id) {
        Section s = getOrThrow(id);
        questionRepository.deleteBySectionId(id);
        sectionRepository.delete(s);
    }

    /**
     * Full section view for the frontend: resolves the current video/slide URLs
     * from generated_assets and includes the section's quiz questions.
     */
    public SectionResponseDTO toDetailDTO(Section s) {
        SectionResponseDTO dto = SectionResponseDTO.from(s);
        dto.setVideoUrl(resolveUrl(s.getVideoAssetId()));
        dto.setSlideUrl(resolveUrl(s.getSlideAssetId()));
        dto.setQuiz(questionRepository.findBySectionIdOrderByOrderIndexAsc(s.getId())
                .stream()
                .map(SectionQuestionResponseDTO::from)
                .toList());
        return dto;
    }

    private String resolveUrl(UUID assetId) {
        if (assetId == null) {
            return null;
        }
        return assetRepository.findById(assetId)
                .map(GeneratedAsset::getUrl)
                .orElse(null);
    }
}
