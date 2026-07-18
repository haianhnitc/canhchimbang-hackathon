package vn.eduone.recommendation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.recommendation.RecommendationModels.GenerateRequest;
import vn.eduone.recommendation.RecommendationModels.GenerateResponse;

@Service
@RequiredArgsConstructor
public class RecommendationClient {

    private final RestClient recommendationRestClient;
    private final RecommendationProperties properties;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Call the AI recommendation pipeline and return its structured {@code data}
     * node (the study plan) for the backend to hand straight to the frontend.
     * Blocks until the LLM call finishes (seconds).
     */
    public JsonNode generate(GenerateRequest request) {
        try {
            String responseBody = recommendationRestClient.post()
                    .uri(properties.getGeneratePath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Recommendation service returned an empty response");
            }

            GenerateResponse response = objectMapper.readValue(responseBody, GenerateResponse.class);
            if (response.getStatusCode() == null || response.getStatusCode() != 200) {
                throw new RuntimeException(response.getMessage() != null
                        ? response.getMessage()
                        : "Recommendation service returned status " + response.getStatusCode());
            }
            if (response.getData() == null || response.getData().isNull()) {
                throw new RuntimeException("Recommendation service returned no data");
            }

            lokiLoggerUtil.info(RecommendationClient.class,
                    "Recommendation generated",
                    lokiLoggerUtil.context("path", properties.getGeneratePath()));
            return response.getData();
        } catch (RestClientResponseException ex) {
            String responseBody = ex.getResponseBodyAsString();
            String message = responseBody != null && !responseBody.isBlank() ? responseBody : ex.getMessage();
            lokiLoggerUtil.error(RecommendationClient.class,
                    "Recommendation request failed",
                    lokiLoggerUtil.context(
                            "path", properties.getGeneratePath(),
                            "statusCode", ex.getStatusCode().value(),
                            "responseBody", responseBody),
                    ex);
            throw new RuntimeException("Recommendation request failed: " + message, ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(RecommendationClient.class,
                    "Recommendation request failed",
                    lokiLoggerUtil.context("path", properties.getGeneratePath()),
                    ex);
            throw new RuntimeException("Recommendation request failed: " + ex.getMessage(), ex);
        }
    }
}
