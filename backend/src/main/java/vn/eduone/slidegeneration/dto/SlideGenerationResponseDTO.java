package vn.eduone.slidegeneration.dto;

import lombok.Builder;
import lombok.Data;
import vn.eduone.asset.entity.AssetStatus;
import vn.eduone.asset.entity.GeneratedAsset;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Step 2 response: the persisted slide asset. Slide generation is synchronous,
 * so this comes back already COMPLETED with a Cloudinary URL (no polling needed).
 */
@Data
@Builder
public class SlideGenerationResponseDTO {

    private UUID id;
    private UUID sectionId;
    private AssetStatus status;
    private String url;
    private Long fileSizeBytes;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SlideGenerationResponseDTO from(GeneratedAsset asset, UUID sectionId) {
        return SlideGenerationResponseDTO.builder()
                .id(asset.getId())
                .sectionId(sectionId)
                .status(asset.getStatus())
                .url(asset.getUrl())
                .fileSizeBytes(asset.getFileSizeBytes())
                .errorMessage(asset.getErrorMessage())
                .createdAt(asset.getCreatedAt())
                .updatedAt(asset.getUpdatedAt())
                .build();
    }
}
