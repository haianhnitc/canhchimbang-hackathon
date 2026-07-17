package vn.eduone.examgeneration.dto.createflow;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExamModeOptionDTO {
    private String code;
    private String title;
    private String description;
}
