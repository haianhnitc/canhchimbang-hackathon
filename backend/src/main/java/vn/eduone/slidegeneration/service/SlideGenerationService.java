package vn.eduone.slidegeneration.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import vn.eduone.asset.entity.AssetStatus;
import vn.eduone.asset.entity.AssetType;
import vn.eduone.asset.entity.GeneratedAsset;
import vn.eduone.asset.repository.GeneratedAssetRepository;
import vn.eduone.lesson.entity.Lesson;
import vn.eduone.lesson.entity.Section;
import vn.eduone.lesson.repository.LessonRepository;
import vn.eduone.lesson.repository.SectionRepository;
import vn.eduone.slidegeneration.dto.GenerateSlideRequestDTO;
import vn.eduone.slidegeneration.dto.PlanSlideRequestDTO;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorClient;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.Asset;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.GenerateResponse;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.LessonInput;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.PlanRequest;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.SlidePlan;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Two-step slide generation, mirroring the AI service's flow:
 *
 *   plan()     — step 1: derive the lesson input from the section, ask the AI
 *                planner for an editable SlidePlan. No DB writes.
 *   generate() — step 2: send the (frontend-edited) plan to the AI, which
 *                renders the .pptx and uploads it to Cloudinary. Persist the
 *                resulting asset and link it onto the section as its slide.
 *
 * Deliberately not @Transactional: the AI call is a multi-second external
 * request, so the writes are done as separate operations afterwards (same as
 * VideoGenerationService) rather than holding a DB connection across the call.
 */
@Service
@RequiredArgsConstructor
public class SlideGenerationService {

    private final GeneratedAssetRepository assetRepository;
    private final SectionRepository sectionRepository;
    private final LessonRepository lessonRepository;
    private final SlideGeneratorClient slideGeneratorClient;
    private final ObjectMapper objectMapper;

    /** Step 1 — plan only. Returns the editable SlidePlan; nothing is persisted. */
    public SlidePlan plan(PlanSlideRequestDTO request) {
        Section section = requireSection(request.getSectionId());

        PlanRequest planRequest = PlanRequest.builder()
                .lesson(LessonInput.builder()
                        .title(section.getTitle())
                        .summary(requireMaterial(section))
                        .build())
                .numSlides(request.getNumSlides())
                .stylePrompt(request.getStylePrompt())
                .templateId(request.getTemplateId())
                .build();

        return slideGeneratorClient.plan(planRequest);
    }

    /**
     * Step 2 — render + upload the (edited) plan, persist the asset, and link it
     * onto the section. Synchronous: the AI call blocks until Cloudinary upload
     * completes, so the asset is returned already COMPLETED. If the AI call
     * fails it throws before anything is persisted (no orphan rows).
     */
    public GeneratedAsset generate(UUID userId, GenerateSlideRequestDTO request) {
        Section section = requireSection(request.getSectionId());
        String material = requireMaterial(section);
        UUID courseId = lessonRepository.findById(section.getLessonId())
                .map(Lesson::getCourseId)
                .orElse(null);

        // External render + upload — done before touching the DB.
        GenerateResponse response = slideGeneratorClient.generate(request.getPlan());
        Asset uploaded = response.getAsset();

        Map<String, Object> metadata = mergeMetadata(response.getMetadata());
        metadata.put("sectionId", section.getId().toString());

        GeneratedAsset asset = assetRepository.save(GeneratedAsset.builder()
                .userId(userId)
                .courseId(courseId)
                .assetType(AssetType.SLIDE)
                .status(AssetStatus.COMPLETED)
                .provider(uploaded.getProvider())
                .url(uploaded.getUrl())
                .publicId(uploaded.getPublicId())
                .resourceType(uploaded.getResourceType())
                .fileSizeBytes(uploaded.getBytes())
                .sourceInput(material)
                .jobId(response.getJobId())
                .metadata(metadata)
                .build());

        // Link the new slide onto the section; drop the previous one so it isn't
        // orphaned (regeneration replaces the section's current slide).
        UUID previousSlideAssetId = section.getSlideAssetId();
        section.setSlideAssetId(asset.getId());
        sectionRepository.save(section);
        if (previousSlideAssetId != null) {
            assetRepository.deleteById(previousSlideAssetId);
        }

        return asset;
    }

    private Section requireSection(UUID sectionId) {
        return sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Section not found: " + sectionId));
    }

    /** Slides prefer the richer {@code content}; fall back to {@code summary}. */
    private String requireMaterial(Section section) {
        String material = firstNonBlank(section.getContent(), section.getSummary());
        if (material == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Section " + section.getId() + " has no content/summary to generate slides from");
        }
        return material;
    }

    private Map<String, Object> mergeMetadata(JsonNode aiMetadata) {
        Map<String, Object> merged = new HashMap<>();
        if (aiMetadata != null && !aiMetadata.isNull()) {
            merged.putAll(objectMapper.convertValue(
                    aiMetadata, new TypeReference<Map<String, Object>>() {}));
        }
        return merged;
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }
}
