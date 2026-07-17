package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.BlueprintSectionRule;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.entity.SectionSubjectConfig;
import vn.eduone.examgeneration.repository.SectionSubjectConfigRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SectionSubjectConfigService {

    private final SectionSubjectConfigRepository repository;
    private final BlueprintSectionRuleService ruleService;
    private final PromptTemplateService promptTemplateService;

    @Transactional(readOnly = true)
    public List<SectionSubjectConfig> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public SectionSubjectConfig findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("SectionSubjectConfig not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<SectionSubjectConfig> findBySectionRule(Long sectionRuleId, boolean activeOnly) {
        return activeOnly
                ? repository.findActiveBySectionRuleIdOrdered(sectionRuleId)
                : repository.findBySectionRuleIdOrdered(sectionRuleId);
    }

    @Transactional
    public SectionSubjectConfig create(Long sectionRuleId, Long basePromptTemplateId, SectionSubjectConfig payload) {
        BlueprintSectionRule sectionRule = ruleService.findById(sectionRuleId);
        PromptTemplate baseTemplate = promptTemplateService.findById(basePromptTemplateId);

        SectionSubjectConfig subject = SectionSubjectConfig.builder()
                .sectionRule(sectionRule)
                .code(payload.getCode())
                .name(payload.getName())
                .basePromptTemplate(baseTemplate)
                .displayOrder(payload.getDisplayOrder())
                .practiceLeafCost(payload.getPracticeLeafCost())
                .defaultSelected(payload.getDefaultSelected())
                .active(payload.getActive())
                .build();

        validate(subject);
        return repository.save(subject);
    }

    @Transactional
    public SectionSubjectConfig update(Long id, SectionSubjectConfig payload) {
        SectionSubjectConfig existing = findById(id);
        existing.setCode(payload.getCode());
        existing.setName(payload.getName());
        existing.setDisplayOrder(payload.getDisplayOrder());
        existing.setPracticeLeafCost(payload.getPracticeLeafCost());
        existing.setDefaultSelected(payload.getDefaultSelected());
        existing.setActive(payload.getActive());

        if (payload.getBasePromptTemplate() != null && payload.getBasePromptTemplate().getId() != null) {
            existing.setBasePromptTemplate(promptTemplateService.findById(payload.getBasePromptTemplate().getId()));
        }

        validate(existing);
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }

    private void validate(SectionSubjectConfig subject) {
        if (subject.getCode() == null || subject.getCode().isBlank()) {
            throw new RuntimeException("Subject code is required");
        }
        if (subject.getName() == null || subject.getName().isBlank()) {
            throw new RuntimeException("Subject name is required");
        }
        if (subject.getPracticeLeafCost() == null || subject.getPracticeLeafCost() < 0) {
            subject.setPracticeLeafCost(0);
        }
        if (subject.getDefaultSelected() == null) {
            subject.setDefaultSelected(false);
        }
        if (subject.getActive() == null) {
            subject.setActive(true);
        }
    }
}
