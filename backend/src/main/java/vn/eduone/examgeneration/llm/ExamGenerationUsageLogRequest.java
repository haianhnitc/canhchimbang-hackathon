package vn.eduone.examgeneration.llm;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class ExamGenerationUsageLogRequest {
    Long generationJobId;
    Long promptExecutionLogId;
    String sectionCode;
    String promptCode;
    Integer iterationIndex;
    Integer inputImageCount;
    Integer outputImageCount;
    String status;
    LocalDateTime createdAt;
}
