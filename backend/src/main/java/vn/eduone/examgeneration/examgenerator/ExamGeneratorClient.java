package vn.eduone.examgeneration.examgenerator;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.GenerateRequest;
import vn.eduone.examgeneration.examgenerator.ExamGeneratorModels.GenerateResponse;
import vn.eduone.logging.LokiLoggerUtil;

@Service
@RequiredArgsConstructor
public class ExamGeneratorClient {

    private final RestClient examGeneratorRestClient;
    private final ExamGeneratorProperties properties;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    public Result generateExam(GenerateRequest request) {
        try {
            String responseBody = examGeneratorRestClient.post()
                    .uri(properties.getGeneratePath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Exam generator returned an empty response");
            }

            lokiLoggerUtil.info(ExamGeneratorClient.class,
                    "Exam generator returned response",
                    lokiLoggerUtil.context(
                            "path", properties.getGeneratePath(),
                            "request", request,
                            "rawResponse", responseBody
                    ));

            GenerateResponse response = objectMapper.readValue(responseBody, GenerateResponse.class);
            if (response.getStatusCode() == null || response.getStatusCode() != 200) {
                throw new RuntimeException(response.getMessage() != null
                        ? response.getMessage()
                        : "Exam generator returned status " + response.getStatusCode());
            }
            if (response.getData() == null) {
                throw new RuntimeException("Exam generator returned no exam data");
            }

            return new Result(request, response, responseBody);
        } catch (RestClientResponseException ex) {
            String responseBody = ex.getResponseBodyAsString();
            String message = responseBody != null && !responseBody.isBlank() ? responseBody : ex.getMessage();
            lokiLoggerUtil.error(ExamGeneratorClient.class,
                    "Exam generator request failed",
                    lokiLoggerUtil.context(
                            "statusCode", ex.getStatusCode().value(),
                            "responseBody", responseBody
                    ),
                    ex);
            throw new RuntimeException("Exam generator request failed: " + message, ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(ExamGeneratorClient.class,
                    "Exam generator request failed",
                    lokiLoggerUtil.context("path", properties.getGeneratePath()),
                    ex);
            throw new RuntimeException("Exam generator request failed: " + ex.getMessage(), ex);
        }
    }

    public record Result(
            GenerateRequest request,
            GenerateResponse response,
            String rawResponse
    ) {
    }

    private String truncate(String value) {
        if (value == null || value.length() <= 8_000) {
            return value;
        }
        return value.substring(0, 8_000) + "...[truncated]";
    }
}
