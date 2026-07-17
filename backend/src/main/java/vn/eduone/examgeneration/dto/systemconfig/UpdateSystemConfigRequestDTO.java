package vn.eduone.examgeneration.dto.systemconfig;

import lombok.Data;

@Data
public class UpdateSystemConfigRequestDTO {
    private String llmProvider;
    private String llmTextModel;
}
