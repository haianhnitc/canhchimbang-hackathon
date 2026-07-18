package vn.eduone.videogeneration.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.eduone.asset.entity.GeneratedAsset;
import vn.eduone.auth.config.CustomUserDetails;
import vn.eduone.videogeneration.dto.GenerateVideoFromPlanRequestDTO;
import vn.eduone.videogeneration.dto.GenerateVideoRequestDTO;
import vn.eduone.videogeneration.dto.PlanVideoRequestDTO;
import vn.eduone.videogeneration.dto.VideoContentPlanResponseDTO;
import vn.eduone.videogeneration.dto.VideoGenerationResponseDTO;
import vn.eduone.videogeneration.service.VideoGenerationService;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.VideoContentPlanResponse;

import java.util.UUID;

/**
 * Two-step video generation:
 *   1. POST /plan     — returns an editable timeline (the frontend tweaks the
 *                       narration/visual notes).
 *   2. POST /generate — renders the edited timeline to an mp4 (uploaded to
 *                       Cloudinary by the AI) and links it onto the section.
 *
 * Also supports one-shot /generate for backward compatibility.
 */
@RestController
@RequestMapping("/api/v1/video-generation")
@RequiredArgsConstructor
public class VideoGenerationController {

    private final VideoGenerationService videoGenerationService;

    @PostMapping("/plan")
    public ResponseEntity<VideoContentPlanResponseDTO> plan(@Valid @RequestBody PlanVideoRequestDTO request) {
        VideoContentPlanResponse aiResponse = videoGenerationService.plan(request);
        VideoContentPlanResponseDTO response = VideoContentPlanResponseDTO.builder()
                .statusCode(200)
                .message("success")
                .title(aiResponse.getTitle())
                .learningObjectives(aiResponse.getLearningObjectives())
                .keyConcepts(aiResponse.getKeyConcepts())
                .clarifiedContent(aiResponse.getClarifiedContent())
                .segments(aiResponse.getSegments())
                .build();
        return ResponseEntity.ok(response);
    }

    @PostMapping("/generate")
    public ResponseEntity<VideoGenerationResponseDTO> generate(
            @Valid @RequestBody GenerateVideoFromPlanRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        UUID userId = userDetails.getUser().getId();
        GeneratedAsset asset = videoGenerationService.generate(userId, request);
        return ResponseEntity.accepted().body(VideoGenerationResponseDTO.from(asset));
    }

    /**
     * One-shot convenience (backward compatibility): runs step 1 (plan) and step 2
     * (render) back-to-back. Kicks off the full pipeline and returns 202 PROCESSING.
     * Prefer /plan + /generate when a human needs to review/edit the timeline first.
     */
    @PostMapping("/generate-onceshot")
    public ResponseEntity<VideoGenerationResponseDTO> generateOneshot(
            @Valid @RequestBody GenerateVideoRequestDTO request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        UUID userId = userDetails.getUser().getId();
        GeneratedAsset asset = videoGenerationService.startGeneration(userId, request);
        return ResponseEntity.accepted().body(VideoGenerationResponseDTO.from(asset));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VideoGenerationResponseDTO> getStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        UUID userId = userDetails.getUser().getId();
        GeneratedAsset asset = videoGenerationService.getForUser(id, userId);
        return ResponseEntity.ok(VideoGenerationResponseDTO.from(asset));
    }
}
