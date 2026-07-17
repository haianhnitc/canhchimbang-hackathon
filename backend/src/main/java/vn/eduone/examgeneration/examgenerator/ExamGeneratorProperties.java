package vn.eduone.examgeneration.examgenerator;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "exam-generator")
public class ExamGeneratorProperties {

    private String baseUrl = "http://localhost:8000";
    private String generatePath = "/exams/generate";
}
