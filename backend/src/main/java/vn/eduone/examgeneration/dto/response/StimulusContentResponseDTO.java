package vn.eduone.examgeneration.dto.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class StimulusContentResponseDTO {
    private String text;
    @JsonAlias("tableContent")
    private String tableContent;
    @JsonAlias("figureContent")
    private String figureContent;
    @JsonAlias("sourceText")
    private String sourceText;
    @JsonAlias("sourceUrl")
    private String sourceUrl;
}
