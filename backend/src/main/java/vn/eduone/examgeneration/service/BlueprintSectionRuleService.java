package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.BlueprintSectionRule;
import vn.eduone.examgeneration.entity.ExamBlueprint;
import vn.eduone.examgeneration.entity.ExamSection;
import vn.eduone.examgeneration.repository.BlueprintSectionRuleRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BlueprintSectionRuleService {

    private final BlueprintSectionRuleRepository repository;
    private final ExamBlueprintService examBlueprintService;
    private final ExamSectionService examSectionService;

    @Transactional(readOnly = true)
    public List<BlueprintSectionRule> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public BlueprintSectionRule findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("BlueprintSectionRule not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<BlueprintSectionRule> findByBlueprintId(Long blueprintId, boolean activeOnly) {
        return activeOnly
                ? repository.findActiveByBlueprintIdOrdered(blueprintId)
                : repository.findByBlueprintIdOrdered(blueprintId);
    }

    @Transactional
    public BlueprintSectionRule create(Long blueprintId, Long sectionId, BlueprintSectionRule payload) {
        ExamBlueprint blueprint = examBlueprintService.findById(blueprintId);
        ExamSection section = examSectionService.findById(sectionId);

        BlueprintSectionRule rule = BlueprintSectionRule.builder()
                .blueprint(blueprint)
                .section(section)
                .displayOrder(payload.getDisplayOrder())
                .requiredSection(payload.getRequiredSection())
                .minSubjectsToChoose(payload.getMinSubjectsToChoose())
                .maxSubjectsToChoose(payload.getMaxSubjectsToChoose())
                .fullQuestionCount(payload.getFullQuestionCount())
                .placementQuestionCount(payload.getPlacementQuestionCount())
                .active(payload.getActive())
                .build();
        validateRule(rule);
        return repository.save(rule);
    }

    @Transactional
    public BlueprintSectionRule update(Long id, BlueprintSectionRule payload) {
        BlueprintSectionRule existing = findById(id);
        existing.setDisplayOrder(payload.getDisplayOrder());
        existing.setRequiredSection(payload.getRequiredSection());
        existing.setMinSubjectsToChoose(payload.getMinSubjectsToChoose());
        existing.setMaxSubjectsToChoose(payload.getMaxSubjectsToChoose());
        existing.setFullQuestionCount(payload.getFullQuestionCount());
        existing.setPlacementQuestionCount(payload.getPlacementQuestionCount());
        existing.setActive(payload.getActive());
        validateRule(existing);
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }

    private void validateRule(BlueprintSectionRule rule) {
        int min = value(rule.getMinSubjectsToChoose(), 1);
        int max = value(rule.getMaxSubjectsToChoose(), 1);
        if (min <= 0 || max <= 0 || min > max) {
            throw new RuntimeException("Invalid subject selection range (min/max)");
        }
        int full = value(rule.getFullQuestionCount(), 0);
        int placement = value(rule.getPlacementQuestionCount(), 0);
        if (full < 0 || placement < 0) {
            throw new RuntimeException("Question counts must be >= 0");
        }
        if (rule.getRequiredSection() == null) {
            rule.setRequiredSection(true);
        }
        if (rule.getActive() == null) {
            rule.setActive(true);
        }
    }

    private int value(Integer value, int fallback) {
        return value == null ? fallback : value;
    }
}
