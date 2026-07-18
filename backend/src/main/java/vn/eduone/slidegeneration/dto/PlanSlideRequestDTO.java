package vn.eduone.slidegeneration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * Step 1 (POST /slide-generation/plan) request. The backend derives the AI
 * lesson input (title + content) from the section; the frontend only chooses
 * how many slides, an optional style hint, and which template.
 */
@Data
public class PlanSlideRequestDTO {

    @NotNull(message = "sectionId is required")
    private UUID sectionId;

    @Min(value = 1, message = "numSlides must be at least 1")
    @Max(value = 20, message = "numSlides must be at most 20")
    private Integer numSlides = 6;

    /** Optional free-text presentation-style guidance injected into the planner prompt. */
    private String stylePrompt;

    /** Registry key selecting the .pptx template to plan/render against. */
    private String templateId = "lesson_default";
}
