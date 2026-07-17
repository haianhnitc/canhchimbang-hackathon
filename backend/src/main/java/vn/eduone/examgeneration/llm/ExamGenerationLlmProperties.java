package vn.eduone.examgeneration.llm;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "examgeneration.llm")
public class ExamGenerationLlmProperties {

    private Provider provider = Provider.DEEPSEEK;

    public enum Provider {
        DEEPSEEK,
        GEMINI
    }
}
