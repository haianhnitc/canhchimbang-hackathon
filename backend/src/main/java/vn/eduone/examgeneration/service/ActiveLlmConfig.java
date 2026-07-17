package vn.eduone.examgeneration.service;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ActiveLlmConfig {
    String provider;
    String textModel;
}
