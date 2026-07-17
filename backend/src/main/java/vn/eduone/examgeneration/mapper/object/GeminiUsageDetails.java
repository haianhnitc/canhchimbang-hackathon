package vn.eduone.examgeneration.mapper.object;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GeminiUsageDetails {
    private Integer inputTokens;
    private Integer outputTokens;
    private Integer totalTokens;
    private Integer thoughtsTokens;
    private Integer cachedContentTokens;
}
