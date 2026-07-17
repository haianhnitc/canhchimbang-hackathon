package vn.eduone.examgeneration.mapper.object;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GeminiUsageContext {

    private Long generationJobId;
    private Long promptExecutionLogId;
    private String sectionCode;
    private String promptCode;
    private Integer iterationIndex;
    private String modelName;
    private Integer inputImageCount;
    private Integer outputImageCount;
    private BigDecimal estimatedCost;
    private String status;
    private String providerRequestId;
    private LocalDateTime createdAt;
}
