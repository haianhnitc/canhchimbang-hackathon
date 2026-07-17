package vn.eduone.examgeneration.deepseek;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.examgeneration.entity.PromptUsageLog;
import vn.eduone.examgeneration.llm.ExamGenerationLlmClient;
import vn.eduone.examgeneration.llm.ExamGenerationTextRequest;
import vn.eduone.examgeneration.llm.ExamGenerationTextResult;
import vn.eduone.examgeneration.llm.ExamGenerationUsageLogRequest;
import vn.eduone.examgeneration.llm.ExamPayloadJsonFormat;
import vn.eduone.examgeneration.service.PromptUsageLogService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DeepSeekExamGenerationLlmClient implements ExamGenerationLlmClient {

    private final RestClient deepSeekRestClient;
    private final DeepSeekProperties properties;
    private final ObjectMapper objectMapper;
    private final PromptUsageLogService promptUsageLogService;
    private final LokiLoggerUtil lokiLoggerUtil;

    @Override
    public String getProviderKey() {
        return "DEEPSEEK";
    }

    @Override
    public String getProviderLabel() {
        return "DeepSeek";
    }

    @Override
    public String getDefaultTextModel() {
        return properties.getModel();
    }

    @Override
    public List<String> getSupportedTextModels() {
        return List.of(properties.getModel());
    }

    @Override
    public ExamGenerationTextResult generateText(ExamGenerationTextRequest request) {
        String modelName = request.getModelName() != null && !request.getModelName().isBlank()
                ? request.getModelName()
                : properties.getModel();
        try {
            String responseBody = deepSeekRestClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(buildRequestBody(request))
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                lokiLoggerUtil.error(DeepSeekExamGenerationLlmClient.class,
                        "DeepSeek returned an empty response body",
                        lokiLoggerUtil.context("model", modelName));
                throw new RuntimeException("DeepSeek returned an empty response");
            }
            JsonNode response = objectMapper.readTree(responseBody);

            String content = response.path("choices").path(0).path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                lokiLoggerUtil.error(DeepSeekExamGenerationLlmClient.class,
                        "DeepSeek response did not contain text content",
                        lokiLoggerUtil.context("model", modelName, "responseId", textValue(response, "id")));
                throw new RuntimeException("No text content in DeepSeek response");
            }

            return ExamGenerationTextResult.builder()
                    .rawText(content)
                    .modelName(response.path("model").asText(modelName))
                    .nativeResponse(response)
                    .build();
        } catch (Exception ex) {
            lokiLoggerUtil.error(DeepSeekExamGenerationLlmClient.class,
                    "DeepSeek text model call failed",
                    lokiLoggerUtil.context("model", modelName),
                    ex);
            throw new RuntimeException("DeepSeek text model call failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String generateImage(String description) {
        throw new UnsupportedOperationException("Image generation is disabled because Gemini support has been removed");
    }

    @Override
    public void logTextUsage(ExamGenerationUsageLogRequest request, ExamGenerationTextResult result) {
        try {
            JsonNode response = result != null && result.getNativeResponse() instanceof JsonNode node ? node : null;
            JsonNode usage = response != null ? response.path("usage") : null;

            PromptUsageLog log = PromptUsageLog.builder()
                    .generationJobId(request.getGenerationJobId())
                    .promptExecutionLogId(request.getPromptExecutionLogId())
                    .sectionCode(request.getSectionCode())
                    .promptCode(request.getPromptCode())
                    .iterationIndex(request.getIterationIndex())
                    .modelName(result != null ? result.getModelName() : properties.getModel())
                    .inputTokens(intValue(usage, "prompt_tokens"))
                    .outputTokens(intValue(usage, "completion_tokens"))
                    .totalTokens(intValue(usage, "total_tokens"))
                    .inputImageCount(defaultInt(request.getInputImageCount()))
                    .outputImageCount(defaultInt(request.getOutputImageCount()))
                    .thoughtsTokens(intValue(usage != null ? usage.path("completion_tokens_details") : null, "reasoning_tokens"))
                    .cachedContentTokens(intValue(usage, "prompt_cache_hit_tokens"))
                    .estimatedCost((BigDecimal) null)
                    .status(request.getStatus())
                    .providerRequestId(textValue(response, "id"))
                    .createdAt(request.getCreatedAt())
                    .build();
            promptUsageLogService.save(log);
        } catch (Exception ignored) {
            // Usage logging should never fail the generation pipeline.
            lokiLoggerUtil.warn(DeepSeekExamGenerationLlmClient.class,
                    "Failed to persist DeepSeek usage log",
                    lokiLoggerUtil.context(
                            "generationJobId", request != null ? request.getGenerationJobId() : null,
                            "promptExecutionLogId", request != null ? request.getPromptExecutionLogId() : null
                    ),
                    ignored);
        }
    }

    private Map<String, Object> buildRequestBody(ExamGenerationTextRequest request) {
        return Map.of(
                "model", request.getModelName() != null && !request.getModelName().isBlank() ? request.getModelName() : properties.getModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", buildSystemPrompt(request.getSystemPrompt())),
                        Map.of("role", "user", "content", request.getUserPrompt())
                ),
                "thinking", Map.of("type", properties.getThinkingType()),
                "max_tokens", properties.getMaxTokens(),
                "response_format", Map.of("type", "json_object")
        );
    }

    private String buildSystemPrompt(String systemPrompt) {
        String basePrompt = systemPrompt == null ? "" : systemPrompt.trim();
        if (basePrompt.isEmpty()) {
            return ExamPayloadJsonFormat.jsonInstruction();
        }
        return basePrompt + "\n\n" + ExamPayloadJsonFormat.jsonInstruction();
    }

    private int intValue(JsonNode node, String field) {
        return node != null ? node.path(field).asInt(0) : 0;
    }

    private String textValue(JsonNode node, String field) {
        return node != null ? node.path(field).asText(null) : null;
    }

    private int defaultInt(Integer value) {
        return value == null ? 0 : value;
    }
}
