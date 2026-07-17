package vn.eduone.examgeneration.dto.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class QuestionAnswerResponseDTO {
    @JsonAlias("answerType")
    private String answerType;
    @JsonAlias("correctOptionId")
    private String correctOptionId;
    @JsonAlias("acceptedAnswers")
    @Builder.Default
    private List<String> acceptedAnswers = new ArrayList<>();
    @JsonAlias("displayAnswer")
    private String displayAnswer;
}
