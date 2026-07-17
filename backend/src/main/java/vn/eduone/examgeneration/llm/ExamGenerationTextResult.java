package vn.eduone.examgeneration.llm;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ExamGenerationTextResult {
    String rawText;
    String modelName;
    Object nativeResponse;
}
