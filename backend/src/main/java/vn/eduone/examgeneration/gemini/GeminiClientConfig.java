package vn.eduone.examgeneration.gemini;

import com.google.genai.Client;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(GeminiProperties.class)
@ConditionalOnProperty(prefix = "gemini", name = "api-key")
public class GeminiClientConfig {

    @Bean
    public Client geminiClient(GeminiProperties properties) {
        return new Client.Builder()
                .apiKey(properties.getApiKey())
                .build();
    }
}
