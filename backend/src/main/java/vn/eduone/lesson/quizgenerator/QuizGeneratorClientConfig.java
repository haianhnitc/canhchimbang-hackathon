package vn.eduone.lesson.quizgenerator;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class QuizGeneratorClientConfig {

    /**
     * Dedicated RestClient for the AI quiz service. Generation is synchronous and
     * runs a multi-step LLM pipeline, so the read timeout is generous (like the
     * slide client) — much shorter than video, which renders for minutes.
     */
    @Bean
    public RestClient quizGeneratorRestClient(RestClient.Builder builder,
                                              QuizGeneratorProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()));
        factory.setReadTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()));

        return builder
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .build();
    }
}
