package vn.eduone.videogeneration.dto;

import lombok.Builder;
import lombok.Data;
import vn.eduone.asset.entity.AssetStatus;
import vn.eduone.asset.entity.GeneratedAsset;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class VideoGenerationResponseDTO {

    private UUID id;
    private AssetStatus status;
    private String url;
    private Double durationSeconds;
    private Long fileSizeBytes;
    private Integer width;
    private Integer height;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static VideoGenerationResponseDTO from(GeneratedAsset asset) {
        return VideoGenerationResponseDTO.builder()
                .id(asset.getId())
                .status(asset.getStatus())
                .url(asset.getUrl())
                .durationSeconds(asset.getDurationSeconds())
                .fileSizeBytes(asset.getFileSizeBytes())
                .width(asset.getWidth())
                .height(asset.getHeight())
                .errorMessage(asset.getErrorMessage())
                .createdAt(asset.getCreatedAt())
                .updatedAt(asset.getUpdatedAt())
                .build();
    }
}
