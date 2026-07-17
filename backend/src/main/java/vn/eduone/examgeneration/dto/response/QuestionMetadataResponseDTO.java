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
public class QuestionMetadataResponseDTO {
    @JsonAlias("examSectionId")
    private Integer examSectionId;
    private Integer grade;
    private String chapter;
    @JsonAlias("difficultyLevel")
    private Integer difficultyLevel;
    @JsonAlias("assessmentTarget")
    @Builder.Default
    private List<String> assessmentTarget = new ArrayList<>();
    @Builder.Default
    private List<String> tags = new ArrayList<>();
}
