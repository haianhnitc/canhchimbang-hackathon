package vn.eduone.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.UUID;

@Data
public class LessonRequestDTO {

    /** Optional: Course table not built yet. */
    private UUID courseId;

    @NotBlank(message = "title is required")
    private String title;

    private Integer orderIndex;
}
