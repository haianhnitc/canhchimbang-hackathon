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
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateVideoFromSegmentsRequest;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.GenerateVideoResponse;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.PlanVideoContentRequest;
import vn.eduone.videogeneration.videogenerator.VideoGeneratorModels.VideoContentPlanResponse;

@Service
@RequiredArgsConstructor
public class VideoGeneratorClient {

    private final RestClient videoGeneratorRestClient;
    private final VideoGeneratorProperties properties;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Step 1 — LLM Content Planner. Returns the clarified content and editable
     * timeline segments (the frontend tweaks narration/visual notes before
     * calling /videos/render).
     */
    public VideoContentPlanResponse plan(PlanVideoContentRequest request) {
        try {
            String responseBody = videoGeneratorRestClient.post()
                    .uri(properties.getContentPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Video planner returned an empty response");
            }

            VideoContentPlanResponse response = objectMapper.readValue(responseBody, VideoContentPlanResponse.class);
            if (response.getSegments() == null || response.getSegments().isEmpty()) {
                throw new RuntimeException("Video planner returned no segments");
            }
            return response;
        } catch (RestClientResponseException ex) {
            String responseBody = ex.getResponseBodyAsString();
            String message = responseBody != null && !responseBody.isBlank() ? responseBody : ex.getMessage();
            lokiLoggerUtil.error(VideoGeneratorClient.class,
                    "Video planner request failed",
                    lokiLoggerUtil.context(
                            "path", properties.getContentPath(),
                            "statusCode", ex.getStatusCode().value(),
                            "responseBody", responseBody
                    ),
                    ex);
            throw new RuntimeException("Video planner request failed: " + message, ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(VideoGeneratorClient.class,
                    "Video planner request failed",
                    lokiLoggerUtil.context("path", properties.getContentPath()),
                    ex);
            throw new RuntimeException("Video planner request failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * Step 2 — Renderer + Cloudinary upload. Blocks until the video is fully
     * rendered and uploaded (can be several minutes) — always invoke this off
     * the request thread. Always invoke off the request thread (renders take
     * 2–5 minutes).
     */
    public GenerateVideoResponse render(GenerateVideoFromSegmentsRequest request) {
        try {
            String responseBody = videoGeneratorRestClient.post()
                    .uri(properties.getRenderPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Video renderer returned an empty response");
            }

            GenerateVideoResponse response = objectMapper.readValue(responseBody, GenerateVideoResponse.class);
            if (response.getStatusCode() == null || response.getStatusCode() != 200) {
                throw new RuntimeException(response.getMessage() != null
                        ? response.getMessage()
                        : "Video renderer returned status " + response.getStatusCode());
            }
            if (response.getAsset() == null || response.getAsset().getUrl() == null) {
                throw new RuntimeException("Video renderer returned no uploaded asset URL");
            }

            lokiLoggerUtil.info(VideoGeneratorClient.class,
                    "Video renderer finished render + upload",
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
                    "Video renderer request failed",
                    lokiLoggerUtil.context(
                            "path", properties.getRenderPath(),
                            "statusCode", ex.getStatusCode().value(),
                            "responseBody", responseBody
                    ),
                    ex);
            throw new RuntimeException("Video renderer request failed: " + message, ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(VideoGeneratorClient.class,
                    "Video renderer request failed",
                    lokiLoggerUtil.context("path", properties.getRenderPath()),
                    ex);
            throw new RuntimeException("Video renderer request failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * Run the AI render pipeline (render → Cloudinary upload). Blocks until the
     * video is fully rendered and uploaded (can be several minutes) — always
     * invoke this off the request thread. (Backward compatibility for one-shot
     * /videos/generate endpoint.)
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
