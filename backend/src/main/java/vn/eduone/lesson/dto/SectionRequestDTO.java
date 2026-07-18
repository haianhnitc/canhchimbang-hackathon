package vn.eduone.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SectionRequestDTO {

    @NotBlank(message = "title is required")
    private String title;

    private String summary;

    private String content;
}
