package vn.eduone.slidegeneration.slidegenerator;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import vn.eduone.logging.LokiLoggerUtil;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.GenerateResponse;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.PlanRequest;
import vn.eduone.slidegeneration.slidegenerator.SlideGeneratorModels.SlidePlan;

@Service
@RequiredArgsConstructor
public class SlideGeneratorClient {

    private final RestClient slideGeneratorRestClient;
    private final SlideGeneratorProperties properties;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Step 1 — LLM Planner. Returns the editable SlidePlan (template_id +
     * slides), which the frontend tweaks before sending it to {@link #generate}.
     */
    public SlidePlan plan(PlanRequest request) {
        try {
            String responseBody = slideGeneratorRestClient.post()
                    .uri(properties.getPlanPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Slide planner returned an empty response");
            }

            SlidePlan plan = objectMapper.readValue(responseBody, SlidePlan.class);
            if (plan.getSlides() == null || plan.getSlides().isEmpty()) {
                throw new RuntimeException("Slide planner returned no slides");
            }
            return plan;
        } catch (RestClientResponseException ex) {
            throw wrap("Slide planner", properties.getPlanPath(), ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(SlideGeneratorClient.class,
                    "Slide planner request failed",
                    lokiLoggerUtil.context("path", properties.getPlanPath()),
                    ex);
            throw new RuntimeException("Slide planner request failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * Step 2 — Renderer + Cloudinary upload. Blocks until the .pptx is rendered
     * and uploaded, then returns the URL + metadata. Always invoke off the
     * request thread is not required (seconds, not minutes), but the dedicated
     * RestClient still carries a generous read timeout.
     */
    public GenerateResponse generate(SlidePlan plan) {
        try {
            // TEMP DEBUG: log the exact JSON body sent to the AI to diagnose the
            // 422 "Field required" — remove once the slide round-trip is fixed.
            try {
                lokiLoggerUtil.info(SlideGeneratorClient.class,
                        "Slide generate outgoing body",
                        lokiLoggerUtil.context("body", objectMapper.writeValueAsString(plan)));
            } catch (Exception logEx) {
                lokiLoggerUtil.error(SlideGeneratorClient.class,
                        "Failed to serialize slide plan for debug log",
                        lokiLoggerUtil.context("path", properties.getGeneratePath()), logEx);
            }

            String responseBody = slideGeneratorRestClient.post()
                    .uri(properties.getGeneratePath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(plan)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Slide generator returned an empty response");
            }

            GenerateResponse response = objectMapper.readValue(responseBody, GenerateResponse.class);
            if (response.getStatusCode() == null || response.getStatusCode() != 200) {
                throw new RuntimeException(response.getMessage() != null
                        ? response.getMessage()
                        : "Slide generator returned status " + response.getStatusCode());
            }
            if (response.getAsset() == null || response.getAsset().getUrl() == null) {
                throw new RuntimeException("Slide generator returned no uploaded asset URL");
            }

            lokiLoggerUtil.info(SlideGeneratorClient.class,
                    "Slide generator finished render + upload",
                    lokiLoggerUtil.context(
                            "jobId", response.getJobId(),
                            "url", response.getAsset().getUrl(),
                            "bytes", response.getAsset().getBytes()
                    ));
            return response;
        } catch (RestClientResponseException ex) {
            throw wrap("Slide generator", properties.getGeneratePath(), ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(SlideGeneratorClient.class,
                    "Slide generator request failed",
                    lokiLoggerUtil.context("path", properties.getGeneratePath()),
                    ex);
            throw new RuntimeException("Slide generator request failed: " + ex.getMessage(), ex);
        }
    }

    private RuntimeException wrap(String label, String path, RestClientResponseException ex) {
        String responseBody = ex.getResponseBodyAsString();
        String message = responseBody != null && !responseBody.isBlank() ? responseBody : ex.getMessage();
        lokiLoggerUtil.error(SlideGeneratorClient.class,
                label + " request failed",
                lokiLoggerUtil.context(
                        "path", path,
                        "statusCode", ex.getStatusCode().value(),
                        "responseBody", responseBody
                ),
                ex);
        return new RuntimeException(label + " request failed: " + message, ex);
    }
}
