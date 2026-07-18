package vn.eduone.videogeneration.videogenerator;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class VideoGeneratorClientConfig {

    /**
     * Dedicated RestClient for the AI video service. Unlike the exam client, the
     * video render is a long synchronous pipeline, so this one carries an
     * explicit long read timeout to avoid being cut off mid-render.
     */
    @Bean
    public RestClient videoGeneratorRestClient(RestClient.Builder builder,
                                               VideoGeneratorProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()));
        factory.setReadTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()));

        return builder
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .build();
    }
}
