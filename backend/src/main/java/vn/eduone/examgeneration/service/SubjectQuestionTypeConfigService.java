package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.entity.SectionSubjectConfig;
import vn.eduone.examgeneration.entity.SubjectQuestionTypeConfig;
import vn.eduone.examgeneration.repository.SubjectQuestionTypeConfigRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectQuestionTypeConfigService {

    private final SubjectQuestionTypeConfigRepository repository;
    private final SectionSubjectConfigService subjectService;
    private final PromptTemplateService promptTemplateService;

    @Transactional(readOnly = true)
    public List<SubjectQuestionTypeConfig> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public SubjectQuestionTypeConfig findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("SubjectQuestionTypeConfig not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<SubjectQuestionTypeConfig> findBySubjectConfig(Long subjectConfigId, boolean activeOnly) {
        return activeOnly
                ? repository.findActiveBySubjectConfigIdOrdered(subjectConfigId)
                : repository.findBySubjectConfigIdOrdered(subjectConfigId);
    }

    @Transactional
    public SubjectQuestionTypeConfig create(Long subjectConfigId, Long promptTemplateId, SubjectQuestionTypeConfig payload) {
        SectionSubjectConfig subject = subjectService.findById(subjectConfigId);
        PromptTemplate promptTemplate = promptTemplateService.findById(promptTemplateId);

        SubjectQuestionTypeConfig questionType = SubjectQuestionTypeConfig.builder()
                .subjectConfig(subject)
                .code(payload.getCode())
                .name(payload.getName())
                .promptTemplate(promptTemplate)
                .displayOrder(payload.getDisplayOrder())
                .active(payload.getActive())
                .build();
        validate(questionType);
        return repository.save(questionType);
    }

    @Transactional
    public SubjectQuestionTypeConfig update(Long id, SubjectQuestionTypeConfig payload) {
        SubjectQuestionTypeConfig existing = findById(id);
        existing.setCode(payload.getCode());
        existing.setName(payload.getName());
        existing.setDisplayOrder(payload.getDisplayOrder());
        existing.setActive(payload.getActive());

        if (payload.getPromptTemplate() != null && payload.getPromptTemplate().getId() != null) {
            existing.setPromptTemplate(promptTemplateService.findById(payload.getPromptTemplate().getId()));
        }

        validate(existing);
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }

    private void validate(SubjectQuestionTypeConfig questionType) {
        if (questionType.getCode() == null || questionType.getCode().isBlank()) {
            throw new RuntimeException("Question type code is required");
        }
        if (questionType.getName() == null || questionType.getName().isBlank()) {
            throw new RuntimeException("Question type name is required");
        }
        if (questionType.getActive() == null) {
            questionType.setActive(true);
        }
    }
}
