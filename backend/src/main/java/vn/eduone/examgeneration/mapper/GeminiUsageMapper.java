package vn.eduone.examgeneration.mapper;

import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.GenerateContentResponseUsageMetadata;
import vn.eduone.examgeneration.entity.PromptUsageLog;
import vn.eduone.examgeneration.mapper.object.GeminiUsageContext;
import vn.eduone.examgeneration.mapper.object.GeminiUsageDetails;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

public final class GeminiUsageMapper {

    private GeminiUsageMapper() {
    }

    public static PromptUsageLog toPromptUsageLog(
            GenerateContentResponse response,
            GeminiUsageContext context
    ) {
        GenerateContentResponseUsageMetadata usage = response != null
                ? response.usageMetadata().orElse(null)
                : null;

        Integer inputTokens = getInt(usage != null ? usage.promptTokenCount().orElse(null) : null);
        Integer outputTokens = getInt(usage != null ? usage.candidatesTokenCount().orElse(null) : null);
        Integer totalTokens = getInt(usage != null ? usage.totalTokenCount().orElse(null) : null);

        if (totalTokens == null) {
            totalTokens = safe(inputTokens) + safe(outputTokens);
        }

        return PromptUsageLog.builder()
                .generationJobId(context.getGenerationJobId())
                .promptExecutionLogId(context.getPromptExecutionLogId())
                .sectionCode(context.getSectionCode())
                .promptCode(context.getPromptCode())
                .iterationIndex(context.getIterationIndex())
                .modelName(context.getModelName())
                .inputTokens(defaultZero(inputTokens))
                .outputTokens(defaultZero(outputTokens))
                .totalTokens(defaultZero(totalTokens))
                .inputImageCount(defaultZero(context.getInputImageCount()))
                .outputImageCount(defaultZero(context.getOutputImageCount()))
                .estimatedCost(context.getEstimatedCost())
                .status(context.getStatus())
                .providerRequestId(context.getProviderRequestId())
                .createdAt(Optional.ofNullable(context.getCreatedAt()).orElse(LocalDateTime.now()))
                .build();
    }

    public static GeminiUsageDetails extractUsageDetails(GenerateContentResponse response) {
        GenerateContentResponseUsageMetadata usage = response != null
                ? response.usageMetadata().orElse(null)
                : null;

        Integer inputTokens = getInt(usage != null ? usage.promptTokenCount().orElse(null) : null);
        Integer outputTokens = getInt(usage != null ? usage.candidatesTokenCount().orElse(null) : null);
        Integer totalTokens = getInt(usage != null ? usage.totalTokenCount().orElse(null) : null);
        Integer thoughtsTokens = getInt(usage != null ? usage.thoughtsTokenCount().orElse(null) : null);
        Integer cachedContentTokens = getInt(usage != null ? usage.cachedContentTokenCount().orElse(null) : null);

        if (totalTokens == null) {
            totalTokens = safe(inputTokens) + safe(outputTokens);
        }

        return GeminiUsageDetails.builder()
                .inputTokens(defaultZero(inputTokens))
                .outputTokens(defaultZero(outputTokens))
                .totalTokens(defaultZero(totalTokens))
                .thoughtsTokens(defaultZero(thoughtsTokens))
                .cachedContentTokens(defaultZero(cachedContentTokens))
                .build();
    }

    private static Integer getInt(Number value) {
        return value == null ? null : value.intValue();
    }

    private static int safe(Integer value) {
        return value == null ? 0 : value;
    }

    private static int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    @SuppressWarnings("deprecation")
    public static BigDecimal estimateCost(
            int inputTokens,
            int outputTokens,
            BigDecimal inputPricePer1k,
            BigDecimal outputPricePer1k
    ) {
        BigDecimal inputCost = inputPricePer1k
                .multiply(BigDecimal.valueOf(inputTokens))
                .divide(BigDecimal.valueOf(1000), 6, BigDecimal.ROUND_HALF_UP);

        BigDecimal outputCost = outputPricePer1k
                .multiply(BigDecimal.valueOf(outputTokens))
                .divide(BigDecimal.valueOf(1000), 6, BigDecimal.ROUND_HALF_UP);

        return inputCost.add(outputCost);
    }
}
