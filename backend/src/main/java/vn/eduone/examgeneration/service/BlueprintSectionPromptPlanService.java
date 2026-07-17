package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.BlueprintSectionPromptPlan;
import vn.eduone.examgeneration.entity.ExamBlueprint;
import vn.eduone.examgeneration.entity.ExamSection;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.repository.BlueprintSectionPromptPlanRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BlueprintSectionPromptPlanService {

    private final BlueprintSectionPromptPlanRepository planRepository;
    private final ExamBlueprintService examBlueprintService;
    private final ExamSectionService examSectionService;
    private final PromptTemplateService promptTemplateService;

    @Transactional(readOnly = true)
    public List<BlueprintSectionPromptPlan> findAll() {
        return planRepository.findAllFetched();
    }

    @Transactional(readOnly = true)
    public BlueprintSectionPromptPlan findById(Long id) {
        return planRepository.findByIdFetched(id)
                .orElseThrow(() -> new RuntimeException("BlueprintSectionPromptPlan not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<BlueprintSectionPromptPlan> findByBlueprintId(Long blueprintId) {
        return planRepository.findByBlueprintId(blueprintId);
    }

    @Transactional(readOnly = true)
    public List<BlueprintSectionPromptPlan> findActivePlansByBlueprintOrdered(Long blueprintId) {
        return planRepository.findByBlueprintIdAndActiveOrderByExecutionOrder(blueprintId, true);
    }

    @Transactional(readOnly = true)
    public List<BlueprintSectionPromptPlan> findByBlueprintIdAndSectionId(Long blueprintId, Long sectionId) {
        return planRepository.findByBlueprintIdAndSectionId(blueprintId, sectionId);
    }

    @Transactional
    public BlueprintSectionPromptPlan save(Long blueprintId, Long sectionId, Long promptTemplateId,
                                           Integer executionOrder, Integer repeatCount,
                                           String purpose, Boolean active) {
        ExamBlueprint blueprint = examBlueprintService.findById(blueprintId);
        ExamSection section = examSectionService.findById(sectionId);
        PromptTemplate promptTemplate = promptTemplateService.findById(promptTemplateId);

        BlueprintSectionPromptPlan plan = BlueprintSectionPromptPlan.builder()
                .blueprint(blueprint)
                .section(section)
                .promptTemplate(promptTemplate)
                .executionOrder(executionOrder)
                .repeatCount(repeatCount)
                .purpose(purpose)
                .active(active)
                .build();
        return planRepository.save(plan);
    }

    @Transactional
    public BlueprintSectionPromptPlan update(Long id, Integer executionOrder, Integer repeatCount,
                                              String purpose, Boolean active) {
        BlueprintSectionPromptPlan plan = findById(id);
        plan.setExecutionOrder(executionOrder);
        plan.setRepeatCount(repeatCount);
        plan.setPurpose(purpose);
        plan.setActive(active);
        return planRepository.save(plan);
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        planRepository.deleteById(id);
    }
}
