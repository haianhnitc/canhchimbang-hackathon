package vn.eduone.videogeneration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.UUID;

@Data
public class GenerateVideoRequestDTO {

    /**
     * Course this video is generated for. Optional for now (no Course table yet);
     * stored on the asset so it can be linked once courses exist.
     */
    private UUID courseId;

    @NotBlank(message = "topic is required")
    private String topic;

    @NotBlank(message = "lectureContent is required")
    private String lectureContent;

    @Min(value = 1, message = "durationMinutes must be at least 1")
    @Max(value = 30, message = "durationMinutes must be at most 30")
    private Integer durationMinutes = 5;

    /** Optional extra instructions injected into the content/timeline prompts. */
    private String requirement;

    /** Optional edge-tts voice override, e.g. "vi-VN-HoaiMyNeural". */
    private String voice;
}
