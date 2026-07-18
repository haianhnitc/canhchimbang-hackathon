package vn.eduone.videogeneration.videogenerator;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "video-generator")
public class VideoGeneratorProperties {

    private String baseUrl = "http://examgenerator:1234";

    // Two-step generation
    private String contentPath = "/videos/content";
    private String renderPath = "/videos/render";

    // One-shot (backward compatibility)
    private String generatePath = "/videos/generate";

    private int connectTimeoutSeconds = 30;
    private int readTimeoutSeconds = 1800;
}
