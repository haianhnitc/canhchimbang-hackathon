package vn.eduone.slidegeneration.slidegenerator;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "slide-generator")
public class SlideGeneratorProperties {

    private String baseUrl = "http://examgenerator:1234";
    private String planPath = "/slides/plan";
    private String generatePath = "/slides/generate";
    private int connectTimeoutSeconds = 30;
    private int readTimeoutSeconds = 300;
}
