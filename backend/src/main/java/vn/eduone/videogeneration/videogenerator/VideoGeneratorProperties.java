package vn.eduone.videogeneration.videogenerator;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "video-generator")
public class VideoGeneratorProperties {

    private String baseUrl = "http://examgenerator:1234";
    private String generatePath = "/videos/generate";
    private int connectTimeoutSeconds = 30;
    private int readTimeoutSeconds = 1800;
}
