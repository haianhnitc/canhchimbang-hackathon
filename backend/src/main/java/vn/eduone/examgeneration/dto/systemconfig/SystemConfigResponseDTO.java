package vn.eduone.examgeneration.dto.systemconfig;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.List;

@Value
@Builder
public class SystemConfigResponseDTO {
    Long id;
    String llmProvider;
    String llmTextModel;
    List<ProviderOptionDTO> providerOptions;
    LocalDateTime updatedAt;
}
