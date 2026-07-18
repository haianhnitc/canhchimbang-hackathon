package vn.eduone.slidegeneration.slidegenerator;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class SlideGeneratorClientConfig {

    /**
     * Dedicated RestClient for the AI slide service. Both steps are synchronous:
     * /plan runs an LLM planner and /generate renders the .pptx + uploads it to
     * Cloudinary — seconds each, not the minutes a video render takes, so the
     * read timeout is much shorter than the video client's.
     */
    @Bean
    public RestClient slideGeneratorRestClient(RestClient.Builder builder,
                                               SlideGeneratorProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()));
        factory.setReadTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()));

        return builder
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .build();
    }
}
