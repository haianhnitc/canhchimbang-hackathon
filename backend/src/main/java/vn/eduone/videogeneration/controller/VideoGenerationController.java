package vn.eduone.videogeneration.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.eduone.asset.entity.GeneratedAsset;
import vn.eduone.auth.config.CustomUserDetails;
import vn.eduone.videogeneration.dto.GenerateVideoRequestDTO;
import vn.eduone.videogeneration.dto.VideoGenerationResponseDTO;
import vn.eduone.videogeneration.service.VideoGenerationService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/video-generation")
@RequiredArgsConstructor
public class VideoGenerationController {

    private final VideoGenerationService videoGenerationService;

    /**
     * Kick off a video render. Returns 202 immediately with a PROCESSING record;
     * the AI service renders + uploads to Cloudinary on a background virtual
     * thread. The client polls {@link #getStatus} until COMPLETED or FAILED.
     */
    @PostMapping("/generate")
    public ResponseEntity<VideoGenerationResponseDTO> generate(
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
