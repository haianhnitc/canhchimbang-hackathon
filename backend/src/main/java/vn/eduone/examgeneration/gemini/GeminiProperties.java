package vn.eduone.examgeneration.gemini;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gemini")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GeminiProperties {
    private String apiKey;
}
