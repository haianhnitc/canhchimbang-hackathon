package vn.eduone.videogeneration.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vn.eduone.asset.entity.AssetStatus;
import vn.eduone.asset.entity.AssetType;
import vn.eduone.asset.entity.GeneratedAsset;
import vn.eduone.asset.repository.GeneratedAssetRepository;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.logging.RequestIdContext;
import vn.eduone.videogeneration.dto.GenerateVideoRequestDTO;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorClient;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.Asset;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateRequest;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateResponse;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoGenerationService {

    private final GeneratedAssetRepository assetRepository;
    private final VideoGeneratorClient videoGeneratorClient;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Create the asset record up front (PROCESSING), kick the long render off on
     * a virtual thread, and return immediately so the HTTP request doesn't wait
     * minutes for the render. Callers poll {@link #getForUser} for the result.
     */
    public GeneratedAsset startGeneration(UUID userId, GenerateVideoRequestDTO request) {
        Map<String, Object> initialMetadata = new HashMap<>();
        initialMetadata.put("topic", request.getTopic());
        initialMetadata.put("durationMinutes", request.getDurationMinutes());
        if (request.getVoice() != null) {
            initialMetadata.put("voice", request.getVoice());
        }

        GeneratedAsset asset = assetRepository.save(GeneratedAsset.builder()
                .userId(userId)
                .courseId(request.getCourseId())
                .assetType(AssetType.VIDEO)
                .status(AssetStatus.PROCESSING)
                .sourceInput(request.getLectureContent())
                .requirement(request.getRequirement())
                .metadata(initialMetadata)
                .build());

        UUID assetId = asset.getId();
        String requestId = RequestIdContext.get();
        Thread.ofVirtual()
                .name("video-gen-" + userId + "-" + assetId)
                .start(RequestIdContext.wrap(requestId, () -> process(assetId, request)));

        return asset;
    }

    public GeneratedAsset getForUser(UUID id, UUID userId) {
        return assetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new EntityNotFoundException("Video not found: " + id));
    }

    /**
     * Background worker: the AI service renders the video AND uploads it to
     * Cloudinary, returning the URL + metadata. We just persist that onto the
     * record. Never rethrows — any failure is captured on the record as FAILED.
     */
    private void process(UUID assetId, GenerateVideoRequestDTO request) {
        try {
            GenerateResponse response = videoGeneratorClient.generate(GenerateRequest.builder()
                    .topic(request.getTopic())
                    .lectureContent(request.getLectureContent())
                    .durationMinutes(request.getDurationMinutes())
                    .requirement(request.getRequirement())
                    .voice(request.getVoice())
                    .build());

            GeneratedAsset asset = assetRepository.findById(assetId)
                    .orElseThrow(() -> new EntityNotFoundException("Asset vanished mid-job: " + assetId));

            Asset uploaded = response.getAsset();
            asset.setProvider(uploaded.getProvider());
            asset.setUrl(uploaded.getUrl());
            asset.setPublicId(uploaded.getPublicId());
            asset.setResourceType(uploaded.getResourceType());
            asset.setFileSizeBytes(uploaded.getBytes());
            asset.setDurationSeconds(uploaded.getDurationSeconds());
            asset.setWidth(uploaded.getWidth());
            asset.setHeight(uploaded.getHeight());
            asset.setJobId(response.getJobId());
            asset.setMetadata(mergeMetadata(asset.getMetadata(), response.getMetadata()));
            asset.setStatus(AssetStatus.COMPLETED);
            assetRepository.save(asset);

            lokiLoggerUtil.info(VideoGenerationService.class,
                    "Video generation completed",
                    lokiLoggerUtil.context("assetId", assetId, "url", uploaded.getUrl()));
        } catch (Exception ex) {
            lokiLoggerUtil.error(VideoGenerationService.class,
                    "Video generation failed",
                    lokiLoggerUtil.context("assetId", assetId),
                    ex);
            assetRepository.findById(assetId).ifPresent(asset -> {
                asset.setStatus(AssetStatus.FAILED);
                asset.setErrorMessage(truncate(ex.getMessage()));
                assetRepository.save(asset);
            });
        }
    }

    /** Merge the AI's returned metadata onto the initial metadata (AI wins on conflict). */
    private Map<String, Object> mergeMetadata(Map<String, Object> base, JsonNode aiMetadata) {
        Map<String, Object> merged = base != null ? new HashMap<>(base) : new HashMap<>();
        if (aiMetadata != null && !aiMetadata.isNull()) {
            Map<String, Object> aiMap = objectMapper.convertValue(
                    aiMetadata, new TypeReference<Map<String, Object>>() {});
            merged.putAll(aiMap);
        }
        return merged;
    }

    private String truncate(String value) {
        if (value == null) return null;
        return value.length() <= 2_000 ? value : value.substring(0, 2_000) + "...[truncated]";
    }
}
