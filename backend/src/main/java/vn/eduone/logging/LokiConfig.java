package vn.eduone.logging;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(LokiProperties.class)
public class LokiConfig {

    @Bean
    public RestClient lokiRestClient(RestClient.Builder builder, LokiProperties properties) {
        if (properties.getUrl() == null || properties.getUrl().isBlank()) {
            return builder.build();
        }
        return builder.baseUrl(properties.getUrl()).build();
    }
}
