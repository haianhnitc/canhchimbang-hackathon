package vn.eduone.examgeneration.gemini;

import com.google.genai.Client;
import com.google.genai.types.Candidate;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.GoogleSearch;
import com.google.genai.types.ImageConfig;
import com.google.genai.types.Part;
import com.google.genai.types.Tool;
import com.google.genai.types.UrlContext;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;
import vn.eduone.examgeneration.llm.ExamGenerationLlmClient;
import vn.eduone.examgeneration.llm.ExamGenerationTextRequest;
import vn.eduone.examgeneration.llm.ExamGenerationTextResult;
import vn.eduone.examgeneration.llm.ExamGenerationUsageLogRequest;
import vn.eduone.examgeneration.mapper.GeminiUsageMapper;
import vn.eduone.examgeneration.mapper.object.GeminiUsageContext;
import vn.eduone.examgeneration.service.PromptUsageLogService;
import vn.eduone.logging.LokiLoggerUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@ConditionalOnBean(Client.class)
public class GeminiExamGenerationLlmClient implements ExamGenerationLlmClient {

    private static final String TEXT_MODEL = "gemini-3-flash-preview";
    private static final String IMAGE_MODEL = "gemini-3.1-flash-image-preview";

    private final Client geminiClient;
    private final PromptUsageLogService promptUsageLogService;
    private final LokiLoggerUtil lokiLoggerUtil;

    @Override
    public String getProviderKey() {
        return "GEMINI";
    }

    @Override
    public String getProviderLabel() {
        return "Gemini";
    }

    @Override
    public String getDefaultTextModel() {
        return TEXT_MODEL;
    }

    @Override
    public List<String> getSupportedTextModels() {
        return List.of(TEXT_MODEL);
    }

    @Override
    public ExamGenerationTextResult generateText(ExamGenerationTextRequest request) {
        GenerateContentConfig.Builder config = GenerateContentConfig.builder();

        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isBlank()) {
            config.systemInstruction(Content.builder()
                    .role("system")
                    .parts(Part.fromText(request.getSystemPrompt()))
                    .build());
        }

        List<Tool> tools = new ArrayList<>();
        if (request.isUseGoogleSearch()) {
            tools.add(Tool.builder().googleSearch(GoogleSearch.builder().build()).build());
        }
        if (request.isUseUrlContext()) {
            tools.add(Tool.builder().urlContext(UrlContext.builder().build()).build());
        }
        if (!tools.isEmpty()) {
            config.tools(tools);
        }

        String modelName = request.getModelName() != null && !request.getModelName().isBlank()
                ? request.getModelName()
                : TEXT_MODEL;
        try {
            GenerateContentResponse response = geminiClient.models.generateContent(
                    modelName,
                    request.getUserPrompt(),
                    config.build());
            return ExamGenerationTextResult.builder()
                    .rawText(extractText(response))
                    .modelName(modelName)
                    .nativeResponse(response)
                    .build();
        } catch (Exception ex) {
            lokiLoggerUtil.error(GeminiExamGenerationLlmClient.class,
                    "Gemini text model call failed",
                    lokiLoggerUtil.context("model", modelName),
                    ex);
            throw new RuntimeException("Gemini text model call failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String generateImage(String description) {
        String imagePrompt = """
        Vẽ hình ảnh dựa trên mô tả như sau:\n
        """ + description + """
        \nHình ảnh phải rõ ràng, chính xác về mặt khoa học. Không tạo ảnh quá phức tạp, nên theo phong cách đồ hoạ phẳng, hình hoạ kỹ thuật. Màu sắc là dạng grayscale (đen trắng). Các số và chữ cái trong ảnh theo kiểu latex. Nội dung hình ảnh tuân theo đúng mô tả, không thêm bất kỳ văn bản nào khác.""";
        GenerateContentConfig config = GenerateContentConfig.builder()
                .responseModalities(List.of("IMAGE"))
                .imageConfig(ImageConfig.builder()
                        .aspectRatio("1:1")
                        .imageSize("512")
                        .build())
                .build();

        try {
            GenerateContentResponse response = geminiClient.models.generateContent(IMAGE_MODEL, imagePrompt, config);
            return extractImageAsDataUri(response)
                    .orElseThrow(() -> new RuntimeException("No image returned from Gemini image model"));
        } catch (Exception ex) {
            lokiLoggerUtil.error(GeminiExamGenerationLlmClient.class,
                    "Gemini image model call failed",
                    lokiLoggerUtil.context("model", IMAGE_MODEL),
                    ex);
            throw new RuntimeException("Gemini image model call failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void logTextUsage(ExamGenerationUsageLogRequest request, ExamGenerationTextResult result) {
        try {
            GenerateContentResponse response = result != null && result.getNativeResponse() instanceof GenerateContentResponse value
                    ? value
                    : null;
            GeminiUsageContext context = GeminiUsageContext.builder()
                    .generationJobId(request.getGenerationJobId())
                    .promptExecutionLogId(request.getPromptExecutionLogId())
                    .sectionCode(request.getSectionCode())
                    .promptCode(request.getPromptCode())
                    .iterationIndex(request.getIterationIndex())
                    .modelName(result != null ? result.getModelName() : TEXT_MODEL)
                    .inputImageCount(request.getInputImageCount())
                    .outputImageCount(request.getOutputImageCount())
                    .status(request.getStatus())
                    .createdAt(request.getCreatedAt() != null ? request.getCreatedAt() : LocalDateTime.now())
                    .build();
            promptUsageLogService.save(GeminiUsageMapper.toPromptUsageLog(response, context));
        } catch (Exception ex) {
            lokiLoggerUtil.warn(GeminiExamGenerationLlmClient.class,
                    "Failed to persist Gemini usage log",
                    lokiLoggerUtil.context(
                            "generationJobId", request != null ? request.getGenerationJobId() : null,
                            "promptExecutionLogId", request != null ? request.getPromptExecutionLogId() : null
                    ),
                    ex);
        }
    }

    private String extractText(GenerateContentResponse response) {
        return response.candidates()
                .orElse(List.of())
                .stream()
                .findFirst()
                .flatMap(Candidate::content)
                .flatMap(Content::parts)
                .orElse(List.of())
                .stream()
                .filter(part -> part.text().isPresent())
                .findFirst()
                .flatMap(Part::text)
                .orElseThrow(() -> new RuntimeException("No text content in Gemini response"));
    }

    private Optional<String> extractImageAsDataUri(GenerateContentResponse response) {
        return response.candidates()
                .orElse(List.of())
                .stream()
                .findFirst()
                .flatMap(Candidate::content)
                .flatMap(Content::parts)
                .orElse(List.of())
                .stream()
                .filter(part -> part.inlineData().isPresent())
                .findFirst()
                .flatMap(Part::inlineData)
                .flatMap(blob -> blob.data()
                        .map(bytes -> {
                            String mimeType = blob.mimeType().orElse("image/png");
                            return "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(bytes);
                        }));
    }
}
