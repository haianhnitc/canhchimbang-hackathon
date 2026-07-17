package vn.eduone.examgeneration.dto.systemconfig;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class ProviderOptionDTO {
    String provider;
    String label;
    List<String> supportedModels;
}
