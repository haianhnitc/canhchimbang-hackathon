package vn.eduone.lesson.quizgenerator;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Config for the AI quiz-generation microservice (POST /exams/generate). Kept
 * separate from the heavy HSA {@code exam-generator.*} config so the lightweight
 * section-quiz flow can carry its own timeout tuned for the 4-step LLM pipeline.
 */
@Data
@Component
@ConfigurationProperties(prefix = "quiz-generator")
public class QuizGeneratorProperties {

    private String baseUrl = "http://examgenerator:1234";
    private String generatePath = "/exams/generate";

    // The exam pipeline runs several sequential LLM calls; give it a generous
    // read timeout (synchronous — the frontend waits on one request).
    private int connectTimeoutSeconds = 30;
    private int readTimeoutSeconds = 300;
}
