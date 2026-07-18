package vn.eduone.videogeneration.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import vn.eduone.asset.entity.AssetStatus;
import vn.eduone.asset.entity.AssetType;
import vn.eduone.asset.entity.GeneratedAsset;
import vn.eduone.asset.repository.GeneratedAssetRepository;
import vn.eduone.lesson.entity.Section;
import vn.eduone.lesson.repository.LessonRepository;
import vn.eduone.lesson.repository.SectionRepository;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.logging.RequestIdContext;
import vn.eduone.videogeneration.dto.GenerateVideoFromPlanRequestDTO;
import vn.eduone.videogeneration.dto.GenerateVideoRequestDTO;
import vn.eduone.videogeneration.dto.PlanVideoRequestDTO;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorClient;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.Asset;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateRequest;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateResponse;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateVideoFromSegmentsRequest;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateVideoResponse;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.PlanVideoContentRequest;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.VideoContentPlanResponse;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoGenerationService {

    private final GeneratedAssetRepository assetRepository;
    private final SectionRepository sectionRepository;
    private final LessonRepository lessonRepository;
    private final VideoGeneratorClient videoGeneratorClient;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Two-step video generation, mirroring the AI service's flow:
     *
     *   plan()     — step 1: derive the lesson input from the section, ask the AI
     *                planner for an editable timeline. No DB writes.
     *   generate() — step 2: send the (frontend-edited) timeline to the AI, which
     *                renders the mp4 and uploads it to Cloudinary. Persist the
     *                resulting asset (PROCESSING), kick async render on a virtual
     *                thread, return immediately.
     */

    /** Step 1 — plan only. Returns the editable timeline; nothing is persisted. */
    public VideoContentPlanResponse plan(PlanVideoRequestDTO request) {
        Section section = requireSection(request.getSectionId());
        String lectureContent = firstNonBlank(section.getContent(), section.getSummary());
        if (lectureContent == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Section " + section.getId() + " has no content/summary to generate video from");
        }

        PlanVideoContentRequest planRequest = PlanVideoContentRequest.builder()
                .topic(section.getTitle())
                .lectureContent(lectureContent)
                .durationMinutes(request.getDurationMinutes())
                .requirement(request.getRequirement())
                .build();

        return videoGeneratorClient.plan(planRequest);
    }

    /**
     * Step 2 — render + upload the (edited) timeline, persist the asset, and
     * link it onto the section. Asynchronous: creates a PROCESSING record,
     * kicks the render off on a virtual thread, and returns immediately. Callers
     * poll {@link #getForUser} for the result.
     */
    public GeneratedAsset generate(UUID userId, GenerateVideoFromPlanRequestDTO request) {
        Section section = requireSection(request.getSectionId());
        String lectureContent = firstNonBlank(section.getContent(), section.getSummary());
        if (lectureContent == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Section " + section.getId() + " has no content/summary to generate video from");
        }

        UUID courseId = lessonRepository.findById(section.getLessonId())
                .map(l -> l.getCourseId())
                .orElse(null);

        Map<String, Object> initialMetadata = new HashMap<>();
        initialMetadata.put("topic", section.getTitle());
        initialMetadata.put("durationMinutes", request.getSegments().size()); // approximate
        initialMetadata.put("sectionId", section.getId().toString());
        if (request.getVoice() != null) {
            initialMetadata.put("voice", request.getVoice());
        }

        GeneratedAsset asset = assetRepository.save(GeneratedAsset.builder()
                .userId(userId)
                .courseId(courseId)
                .assetType(AssetType.VIDEO)
                .status(AssetStatus.PROCESSING)
                .sourceInput(lectureContent)
                .metadata(initialMetadata)
                .build());

        // Link the (in-progress) video onto the section; drop the previous one
        // so it isn't orphaned (regeneration replaces the section's current video).
        UUID previousVideoAssetId = section.getVideoAssetId();
        section.setVideoAssetId(asset.getId());
        sectionRepository.save(section);
        if (previousVideoAssetId != null) {
            assetRepository.deleteById(previousVideoAssetId);
        }

        GenerateVideoFromSegmentsRequest aiRequest = GenerateVideoFromSegmentsRequest.builder()
                .title(section.getTitle())
                .segments(request.getSegments())
                .voice(request.getVoice())
                .build();

        UUID assetId = asset.getId();
        String requestId = RequestIdContext.get();
        Thread.ofVirtual()
                .name("video-gen-" + userId + "-" + assetId)
                .start(RequestIdContext.wrap(requestId, () -> processRender(assetId, aiRequest)));

        return asset;
    }

    /**
     * Create the asset record up front (PROCESSING), kick the long render off on
     * a virtual thread, and return immediately so the HTTP request doesn't wait
     * minutes for the render. Callers poll {@link #getForUser} for the result.
     *
     * Input is always a section: the backend derives the AI topic from the
     * section title and the lecture content from the section summary, derives the
     * course from the section's lesson, and links the resulting asset back onto
     * the section (videoAssetId).
     *
     * (Backward compatibility: one-shot /videos/generate endpoint.)
     */
    public GeneratedAsset startGeneration(UUID userId, GenerateVideoRequestDTO request) {
        Section section = sectionRepository.findById(request.getSectionId())
                .orElseThrow(() -> new EntityNotFoundException("Section not found: " + request.getSectionId()));

        String topic = section.getTitle();
        String lectureContent = firstNonBlank(section.getContent(), section.getSummary());
        if (lectureContent == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Section " + section.getId() + " has no content/summary to generate video from");
        }

        UUID courseId = lessonRepository.findById(section.getLessonId())
                .map(l -> l.getCourseId())
                .orElse(null);

        Map<String, Object> initialMetadata = new HashMap<>();
        initialMetadata.put("topic", topic);
        initialMetadata.put("durationMinutes", request.getDurationMinutes());
        initialMetadata.put("sectionId", section.getId().toString());
        if (request.getVoice() != null) {
            initialMetadata.put("voice", request.getVoice());
        }

        GeneratedAsset asset = assetRepository.save(GeneratedAsset.builder()
                .userId(userId)
                .courseId(courseId)
                .assetType(AssetType.VIDEO)
                .status(AssetStatus.PROCESSING)
                .sourceInput(lectureContent)
                .requirement(request.getRequirement())
                .metadata(initialMetadata)
                .build());

        // Link the (in-progress) video onto the section so reads resolve it as
        // the current video even while it is still rendering.
        UUID previousVideoAssetId = section.getVideoAssetId();
        section.setVideoAssetId(asset.getId());
        sectionRepository.save(section);

        // Regeneration: drop the section's previous video asset so it isn't orphaned.
        if (previousVideoAssetId != null) {
            assetRepository.deleteById(previousVideoAssetId);
        }

        GenerateRequest aiRequest = GenerateRequest.builder()
                .topic(topic)
                .lectureContent(lectureContent)
                .durationMinutes(request.getDurationMinutes())
                .requirement(request.getRequirement())
                .voice(request.getVoice())
                .build();

        UUID assetId = asset.getId();
        String requestId = RequestIdContext.get();
        Thread.ofVirtual()
                .name("video-gen-" + userId + "-" + assetId)
                .start(RequestIdContext.wrap(requestId, () -> process(assetId, aiRequest)));

        return asset;
    }

    public GeneratedAsset getForUser(UUID id, UUID userId) {
        return assetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new EntityNotFoundException("Video not found: " + id));
    }

    private Section requireSection(UUID sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Section not found: " + sectionId));
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    /**
     * Background worker (step 2): the AI service renders the video AND uploads it to
     * Cloudinary, returning the URL + metadata. We just persist that onto the
     * record. Never rethrows — any failure is captured on the record as FAILED.
     */
    private void processRender(UUID assetId, GenerateVideoFromSegmentsRequest aiRequest) {
        try {
            GenerateVideoResponse response = videoGeneratorClient.render(aiRequest);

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
                    "Video rendering completed",
                    lokiLoggerUtil.context("assetId", assetId, "url", uploaded.getUrl()));
        } catch (Exception ex) {
            lokiLoggerUtil.error(VideoGenerationService.class,
                    "Video rendering failed",
                    lokiLoggerUtil.context("assetId", assetId),
                    ex);
            assetRepository.findById(assetId).ifPresent(asset -> {
                asset.setStatus(AssetStatus.FAILED);
                asset.setErrorMessage(truncate(ex.getMessage()));
                assetRepository.save(asset);
            });
        }
    }

    /**
     * Background worker (backward compatibility): the AI service renders the
     * video AND uploads it to Cloudinary, returning the URL + metadata. We just
     * persist that onto the record. Never rethrows — any failure is captured on
     * the record as FAILED.
     */
    private void process(UUID assetId, GenerateRequest aiRequest) {
        try {
            GenerateResponse response = videoGeneratorClient.generate(aiRequest);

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
