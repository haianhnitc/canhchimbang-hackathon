package vn.eduone.examgeneration.dto.examstructure;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.eduone.examgeneration.entity.ExamGenerationOption;
import vn.eduone.examgeneration.gemini.dto.PromptRequest;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BuildExamPlanResponseDTO {
    private Long blueprintId;
    private String blueprintCode;
    private ExamGenerationOption option;
    private Integer estimatedLeaves;

    @Builder.Default
    private List<PromptRequest> prompts = new ArrayList<>();

    @Builder.Default
    private List<PlanItemDTO> items = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlanItemDTO {
        private Long sectionRuleId;
        private String sectionCode;
        private String sectionName;
        private Long subjectConfigId;
        private String subjectCode;
        private String subjectName;
        private Integer questionCount;
        private Integer estimatedLeaves;
    }
}
