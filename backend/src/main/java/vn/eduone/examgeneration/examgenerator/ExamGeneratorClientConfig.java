package vn.eduone.examgeneration.examgenerator;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ExamGeneratorClientConfig {

    @Bean
    public RestClient examGeneratorRestClient(RestClient.Builder builder, ExamGeneratorProperties properties) {
        return builder
                .baseUrl(properties.getBaseUrl())
                .build();
    }
}
