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
    private String title;
    private LocalDateTime createdAt;

    /** Sections of this lesson, each with resolved video/slide URLs + quiz. */
    private List<SectionResponseDTO> sections;

    public static LessonResponseDTO from(Lesson lesson) {
        return LessonResponseDTO.builder()
                .id(lesson.getId())
                .title(lesson.getTitle())
                .createdAt(lesson.getCreatedAt())
                .build();
    }
}
