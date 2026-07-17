package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.dto.createflow.ExamModeOptionDTO;
import vn.eduone.examgeneration.dto.createflow.ExamTypeOptionDTO;
import vn.eduone.examgeneration.entity.ExamBlueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CreateExamFlowService {

    private final ExamBlueprintService examBlueprintService;

    @Transactional(readOnly = true)
    public List<ExamTypeOptionDTO> getExamTypes() {
        return examBlueprintService.findAll().stream()
                .filter(blueprint -> Boolean.TRUE.equals(blueprint.getActive()))
                .sorted(Comparator.comparing(ExamBlueprint::getId))
                .map(this::toExamTypeOption)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamModeOptionDTO> getModes(Long blueprintId) {
        if (blueprintId == null) {
            return defaultModes();
        }

        ExamBlueprint blueprint = examBlueprintService.findById(blueprintId);
        List<ExamModeOptionDTO> modes = new ArrayList<>();
        if (Boolean.TRUE.equals(blueprint.getAllowFullMode())) {
            modes.add(fullMode());
        }
        if (Boolean.TRUE.equals(blueprint.getAllowPracticeMode())) {
            modes.add(practiceMode());
        }

        if (modes.isEmpty()) {
            return defaultModes();
        }
        return modes;
    }

    private List<ExamModeOptionDTO> defaultModes() {
        return List.of(fullMode(), practiceMode());
    }

    private ExamModeOptionDTO fullMode() {
        return ExamModeOptionDTO.builder()
                .code("FULL")
                .title("Đề thi thử")
                .description("Tạo một đề thi theo cấu trúc chuẩn. Bạn có thể chọn độ khó")
                .build();
    }

    private ExamModeOptionDTO practiceMode() {
        return ExamModeOptionDTO.builder()
                .code("PRACTICE")
                .title("Câu hỏi luyện tập")
                .description("Tạo các bài luyện tập chuyên sâu theo từng chủ đề cụ thể")
                .build();
    }

    private ExamTypeOptionDTO toExamTypeOption(ExamBlueprint blueprint) {
        return ExamTypeOptionDTO.builder()
                .id(blueprint.getId())
                .code(blueprint.getCode())
                .name(blueprint.getName())
                .logoUrl(blueprint.getLogoUrl())
                .isActive(normalizeIsActive(blueprint.getIsActive()))
                .build();
    }

    private int normalizeIsActive(Integer value) {
        if (value == null) {
            return 0;
        }
        if (value < -1) {
            return -1;
        }
        if (value > 1) {
            return 1;
        }
        return value;
    }
}
