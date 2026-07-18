package vn.eduone.slidegeneration.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.eduone.asset.entity.GeneratedAsset;
import vn.eduone.auth.config.CustomUserDetails;
import vn.eduone.slidegeneration.dto.GenerateSlideRequestDTO;
import vn.eduone.slidegeneration.dto.PlanSlideRequestDTO;
import vn.eduone.slidegeneration.dto.SlideGenerationResponseDTO;
import vn.eduone.slidegeneration.service.SlideGenerationService;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.SlidePlan;

import java.util.UUID;

/**
 * Two-step slide generation:
 *   1. POST /plan     — returns an editable SlidePlan (the frontend tweaks the
 *                       placeholder text).
 *   2. POST /generate — renders the edited plan to a .pptx (uploaded to
 *                       Cloudinary by the AI) and links it onto the section.
 */
@RestController
@RequestMapping("/api/v1/slide-generation")
@RequiredArgsConstructor
public class SlideGenerationController {

    private final SlideGenerationService slideGenerationService;

    @PostMapping("/plan")
    public ResponseEntity<SlidePlan> plan(@Valid @RequestBody PlanSlideRequestDTO request) {
        return ResponseEntity.ok(slideGenerationService.plan(request));
    }

    @PostMapping("/generate")
    public ResponseEntity<SlideGenerationResponseDTO> generate(
            @Valid @RequestBody GenerateSlideRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        UUID userId = userDetails.getUser().getId();
        GeneratedAsset asset = slideGenerationService.generate(userId, request);
        return ResponseEntity.ok(SlideGenerationResponseDTO.from(asset, request.getSectionId()));
    }
}
