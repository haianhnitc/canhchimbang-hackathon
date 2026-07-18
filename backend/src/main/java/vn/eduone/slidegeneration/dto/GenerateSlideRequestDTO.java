package vn.eduone.slidegeneration.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.SlidePlan;

import java.util.UUID;

/**
 * Step 2 (POST /slide-generation/generate) request: the section to attach the
 * deck to, plus the (frontend-edited) SlidePlan returned from step 1. The plan
 * is self-describing — it carries its own template_id — so nothing else about
 * the template is needed here.
 */
@Data
public class GenerateSlideRequestDTO {

    @NotNull(message = "sectionId is required")
    private UUID sectionId;

    @Valid
    @NotNull(message = "plan is required")
    private SlidePlan plan;
}
