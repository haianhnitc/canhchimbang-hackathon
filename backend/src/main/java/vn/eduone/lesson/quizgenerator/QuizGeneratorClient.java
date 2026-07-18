package vn.eduone.lesson.quizgenerator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import vn.eduone.lesson.quizgenerator.QuizGeneratorModels.GenerateRequest;
import vn.eduone.lesson.quizgenerator.QuizGeneratorModels.GenerateResponse;
import vn.eduone.logging.LokiLoggerUtil;

@Service
@RequiredArgsConstructor
public class QuizGeneratorClient {

    private final RestClient quizGeneratorRestClient;
    private final QuizGeneratorProperties properties;
    private final ObjectMapper objectMapper;
    private final LokiLoggerUtil lokiLoggerUtil;

    /**
     * Call the AI exam pipeline and return the raw quiz text for
     * {@code QuizTextParser}. Blocks until the multi-step LLM pipeline finishes
     * (seconds) — invoke off the request thread if that ever becomes an issue.
     *
     * The AI wraps output in {status_code, message, data}, where {@code data} is
     * the raw #Question/#Option/#Answer string; we return {@code data.asText()}.
     * Any unexpected non-textual shape is returned as its JSON string, which the
     * tolerant parser rejects with a clear "no questions" error upstream.
     */
    public String generate(GenerateRequest request) {
        try {
            String responseBody = quizGeneratorRestClient.post()
                    .uri(properties.getGeneratePath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            if (responseBody == null || responseBody.isBlank()) {
                throw new RuntimeException("Quiz generator returned an empty response");
            }

            GenerateResponse response = objectMapper.readValue(responseBody, GenerateResponse.class);
            if (response.getStatusCode() == null || response.getStatusCode() != 200) {
                throw new RuntimeException(response.getMessage() != null
                        ? response.getMessage()
                        : "Quiz generator returned status " + response.getStatusCode());
            }

            JsonNode data = response.getData();
            if (data == null || data.isNull()) {
                throw new RuntimeException("Quiz generator returned no exam data");
            }

            String rawText = data.isTextual() ? data.asText() : data.toString();

            lokiLoggerUtil.info(QuizGeneratorClient.class,
                    "Quiz generator returned response",
                    lokiLoggerUtil.context(
                            "path", properties.getGeneratePath(),
                            "topic", request.getTopic(),
                            "numQuestions", request.getNumQuestions()
                    ));
            return rawText;
        } catch (RestClientResponseException ex) {
            String responseBody = ex.getResponseBodyAsString();
            String message = responseBody != null && !responseBody.isBlank() ? responseBody : ex.getMessage();
            lokiLoggerUtil.error(QuizGeneratorClient.class,
                    "Quiz generator request failed",
                    lokiLoggerUtil.context(
                            "path", properties.getGeneratePath(),
                            "statusCode", ex.getStatusCode().value(),
                            "responseBody", responseBody
                    ),
                    ex);
            throw new RuntimeException("Quiz generator request failed: " + message, ex);
        } catch (Exception ex) {
            lokiLoggerUtil.error(QuizGeneratorClient.class,
                    "Quiz generator request failed",
                    lokiLoggerUtil.context("path", properties.getGeneratePath()),
                    ex);
            throw new RuntimeException("Quiz generator request failed: " + ex.getMessage(), ex);
        }
    }
}
