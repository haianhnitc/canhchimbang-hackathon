package vn.eduone.examgeneration.dto.examstructure;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import vn.eduone.examgeneration.entity.ExamGenerationOption;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BuildExamPlanRequestDTO {
    private Long blueprintId;
    private ExamGenerationOption option;
    private Long practiceSubjectConfigId;

    @Builder.Default
    private List<SectionSelectionDTO> sectionSelections = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SectionSelectionDTO {
        private Long sectionRuleId;

        @Builder.Default
        private List<Long> subjectConfigIds = new ArrayList<>();
    }
}
