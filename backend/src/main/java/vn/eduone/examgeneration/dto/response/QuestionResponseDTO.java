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
public class QuestionResponseDTO {
    private Integer id;
    private String subject;
    @JsonAlias("questionType")
    private String questionType;
    @JsonAlias("stimulusId")
    private String stimulusId;
    private String content;
    @JsonAlias("figureContent")
    private String figureContent;
    @JsonAlias("tableContent")
    private String tableContent;
    @Builder.Default
    private List<QuestionOptionResponseDTO> options = new ArrayList<>();
    private QuestionAnswerResponseDTO answer;
    private QuestionSolutionResponseDTO solution;
    private QuestionMetadataResponseDTO metadata;
}
