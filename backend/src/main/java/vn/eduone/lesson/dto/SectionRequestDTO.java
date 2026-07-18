package vn.eduone.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class SectionRequestDTO {

    @NotNull(message = "lessonId is required")
    private UUID lessonId;

    @NotBlank(message = "title is required")
    private String title;

    private String summary;

    private String content;

    private Integer orderIndex;
}
