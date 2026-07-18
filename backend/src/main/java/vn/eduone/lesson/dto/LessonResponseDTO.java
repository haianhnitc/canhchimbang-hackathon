package vn.eduone.lesson.dto;

import lombok.Builder;
import lombok.Data;
import vn.eduone.lesson.entity.Lesson;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class LessonResponseDTO {

    private UUID id;
    private UUID courseId;
    private String title;
    private Integer orderIndex;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** Populated on lesson-detail reads; null in listings. */
    private List<SectionResponseDTO> sections;

    public static LessonResponseDTO from(Lesson lesson) {
        return LessonResponseDTO.builder()
                .id(lesson.getId())
                .courseId(lesson.getCourseId())
                .title(lesson.getTitle())
                .orderIndex(lesson.getOrderIndex())
                .createdAt(lesson.getCreatedAt())
                .updatedAt(lesson.getUpdatedAt())
                .build();
    }
}
