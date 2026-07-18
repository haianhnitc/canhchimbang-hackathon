package vn.eduone.recommendation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RecommendationClientConfig {

    /**
     * Dedicated RestClient for the AI recommendation service. A single synchronous
     * LLM call (survey text in, structured study plan out) — seconds, so a
     * generous-but-modest read timeout like the slide/quiz clients.
     */
    @Bean
    public RestClient recommendationRestClient(RestClient.Builder builder,
                                               RecommendationProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()));
        factory.setReadTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()));

        return builder
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .build();
    }
}
