package vn.eduone.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LessonRequestDTO {

    @NotBlank(message = "title is required")
    private String title;
}
