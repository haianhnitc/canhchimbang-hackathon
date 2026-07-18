package vn.eduone.videogeneration.videogenerator;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateRequest;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateResponse;

@Service
@RequiredArgsConstructor
public class VideoGeneratorClient {

    private final RestClient videoGeneratorRestClient;
    private final VideoGeneratorProperties properties;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Run the AI render pipeline (render → Cloudinary upload). Blocks until the
     * video is fully rendered and uploaded (can be several minutes) — always
     * invoke this off the request thread.
     */
    public GenerateResponse generate(GenerateRequest request) {
        try {
            String responseBody = videoGeneratorRestClient.post()
                    .uri(properties.getGeneratePath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Video generator returned an empty response");
            }

            GenerateResponse response = objectMapper.readValue(responseBody, GenerateResponse.class);
            if (response.getStatusCode() == null || response.getStatusCode() != 200) {
                throw new RuntimeException(response.getMessage() != null
                        ? response.getMessage()
                        : "Video generator returned status " + response.getStatusCode());
            }
            if (response.getAsset() == null || response.getAsset().getUrl() == null) {
                throw new RuntimeException("Video generator returned no uploaded asset URL");
            }

            lokiLoggerUtil.info(VideoGeneratorClient.class,
                    "Video generator finished render + upload",
                    lokiLoggerUtil.context(
                            "jobId", response.getJobId(),
                            "url", response.getAsset().getUrl(),
                            "bytes", response.getAsset().getBytes()
                    ));
            return response;
        } catch (RestClientResponseException ex) {
            String responseBody = ex.getResponseBodyAsString();
            String message = responseBody != null && !responseBody.isBlank() ? responseBody : ex.getMessage();
            lokiLoggerUtil.error(VideoGeneratorClient.class,
                    "Video generator request failed",
                    lokiLoggerUtil.context(
                            "statusCode", ex.getStatusCode().value(),
                            "responseBody", responseBody
                    ),
                    ex);
            throw new RuntimeException("Video generator request failed: " + message, ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(VideoGeneratorClient.class,
                    "Video generator request failed",
                    lokiLoggerUtil.context("path", properties.getGeneratePath()),
                    ex);
            throw new RuntimeException("Video generator request failed: " + ex.getMessage(), ex);
        }
    }
}
