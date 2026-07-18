package vn.eduone.videogeneration.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.TimelineSegment;

import java.util.List;
import java.util.UUID;

/**
 * Step 2 (POST /video-generation/generate) request: the section to attach the
 * video to, plus the (frontend-edited) timeline segments from step 1, plus an
 * optional voice override.
 */
@Data
public class GenerateVideoFromPlanRequestDTO {

    @NotNull(message = "sectionId is required")
    private UUID sectionId;

    @Valid
    @NotNull(message = "segments is required")
    private List<TimelineSegment> segments;

    /** Optional edge-tts voice override, e.g. "vi-VN-HoaiMyNeural". */
    private String voice;
}
