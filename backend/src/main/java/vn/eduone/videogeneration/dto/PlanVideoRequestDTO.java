package vn.eduone.videogeneration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * Step 1 (POST /video-generation/plan) request. The backend derives the AI
 * topic (section title) and content (section summary) from the section; the
 * frontend only chooses duration and optional style guidance.
 */
@Data
public class PlanVideoRequestDTO {

    @NotNull(message = "sectionId is required")
    private UUID sectionId;

    @Min(value = 1, message = "durationMinutes must be at least 1")
    @Max(value = 4, message = "durationMinutes must be at most 4")
    private Integer durationMinutes = 3;

    /** Optional extra instructions injected into the content/timeline prompts. */
    private String requirement;
}
