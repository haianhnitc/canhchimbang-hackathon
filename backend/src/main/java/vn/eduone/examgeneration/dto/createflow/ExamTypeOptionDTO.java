package vn.eduone.examgeneration.dto.createflow;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExamTypeOptionDTO {
    private Long id;
    private String code;
    private String name;

    @JsonProperty("logo_url")
    private String logoUrl;

    @JsonProperty("is_active")
    private Integer isActive;
}
