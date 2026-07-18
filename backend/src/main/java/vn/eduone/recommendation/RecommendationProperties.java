package vn.eduone.recommendation;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "recommendation-generator")
public class RecommendationProperties {

    private String baseUrl = "http://examgenerator:1234";
    private String generatePath = "/recommendations/generate";
    private int connectTimeoutSeconds = 30;
    private int readTimeoutSeconds = 300;
}
