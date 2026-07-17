package vn.eduone.examgeneration.dto.examstructure;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamStructureResponseDTO {
    private Long blueprintId;
    private String blueprintCode;
    private String blueprintName;
    private String logoUrl;
    private Boolean active;

    @Builder.Default
    private List<SectionRuleDTO> sectionRules = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SectionRuleDTO {
        private Long sectionRuleId;
        private Long sectionId;
        private String sectionCode;
        private String sectionName;
        private String sectionDescription;
        private Integer displayOrder;
        private Boolean requiredSection;
        private Integer minSubjectsToChoose;
        private Integer maxSubjectsToChoose;
        private Integer fullQuestionCount;
        private Integer placementQuestionCount;
        private Boolean active;

        @Builder.Default
        private List<SubjectDTO> subjects = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubjectDTO {
        private Long subjectConfigId;
        private String code;
        private String name;
        private Long basePromptTemplateId;
        private String basePromptTemplateCode;
        private String basePromptTemplateName;
        private Integer displayOrder;
        private Integer practiceLeafCost;
        private Boolean defaultSelected;
        private Boolean active;

        @Builder.Default
        private List<QuestionTypeDTO> questionTypes = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionTypeDTO {
        private Long id;
        private String code;
        private String name;
        private Long promptTemplateId;
        private String promptTemplateCode;
        private String promptTemplateName;
        private Integer displayOrder;
        private Boolean active;
    }
}
