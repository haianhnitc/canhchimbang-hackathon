package vn.eduone.examgeneration.llm;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ExamGenerationTextRequest {
    String modelName;
    String systemPrompt;
    String userPrompt;
    boolean useGoogleSearch;
    boolean useUrlContext;
}
