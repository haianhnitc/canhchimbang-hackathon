package vn.eduone.lesson.dto;

import lombok.Builder;
import lombok.Data;
import vn.eduone.lesson.entity.Section;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class SectionResponseDTO {

    private UUID id;
    private UUID lessonId;
    private String title;
    private String summary;
    private String content;
    private Integer orderIndex;

    // Generated assets for this section (id + resolved public URL, null if none/not ready).
    private UUID videoAssetId;
    private String videoUrl;
    private UUID slideAssetId;
    private String slideUrl;

    /** Populated on section-detail reads; null in lighter listings. */
    private List<SectionQuestionResponseDTO> quiz;

    /**
     * Base mapping without resolved asset URLs or quiz. The service layer fills
     * videoUrl/slideUrl/quiz where needed (it has the asset + question repos).
     */
    public static SectionResponseDTO from(Section s) {
        return SectionResponseDTO.builder()
                .id(s.getId())
                .lessonId(s.getLessonId())
                .title(s.getTitle())
                .summary(s.getSummary())
                .content(s.getContent())
                .orderIndex(s.getOrderIndex())
                .videoAssetId(s.getVideoAssetId())
                .slideAssetId(s.getSlideAssetId())
                .build();
    }
}
