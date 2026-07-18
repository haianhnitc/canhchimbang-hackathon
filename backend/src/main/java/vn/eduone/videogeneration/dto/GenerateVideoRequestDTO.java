package vn.eduone.videogeneration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class GenerateVideoRequestDTO {

    /**
     * Section to generate the video for. The backend pulls the topic (section
     * title) and content (section summary) from it, and links the resulting
     * asset back onto the section.
     */
    @NotNull(message = "sectionId is required")
    private UUID sectionId;

    @Min(value = 1, message = "durationMinutes must be at least 1")
    @Max(value = 4, message = "durationMinutes must be at most 4")
    private Integer durationMinutes = 3;

    /** Optional extra instructions injected into the content/timeline prompts. */
    private String requirement;

    /** Optional edge-tts voice override, e.g. "vi-VN-HoaiMyNeural". */
    private String voice;
}
