package vn.eduone.videogeneration.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.KeyConcept;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.TimelineSegment;

import java.util.List;

/**
 * Step 1 response (POST /video-generation/plan): the clarified content and
 * editable timeline segments for the frontend to review/edit before calling
 * step 2 /generate.
 */
@Data
@Builder
public class VideoContentPlanResponseDTO {

    private int statusCode;
    private String message;
    private String title;

    @JsonProperty("learning_objectives")
    private List<String> learningObjectives;

    @JsonProperty("key_concepts")
    private List<KeyConcept> keyConcepts;

    @JsonProperty("clarified_content")
    private String clarifiedContent;

    private List<TimelineSegment> segments;
}
