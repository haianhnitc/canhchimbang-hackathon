package vn.eduone.examgeneration.llm;

public interface ExamGenerationLlmClient {

    String getProviderKey();

    String getProviderLabel();

    String getDefaultTextModel();

    java.util.List<String> getSupportedTextModels();

    ExamGenerationTextResult generateText(ExamGenerationTextRequest request);

    String generateImage(String description);

    void logTextUsage(ExamGenerationUsageLogRequest request, ExamGenerationTextResult result);
}
