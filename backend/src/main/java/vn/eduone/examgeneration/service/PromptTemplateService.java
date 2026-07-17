package vn.eduone.examgeneration.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.entity.PromptTemplateScope;
import vn.eduone.examgeneration.gemini.dto.PromptRequest;
import vn.eduone.examgeneration.repository.PromptTemplateRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PromptTemplateService {

    private final PromptTemplateRepository promptTemplateRepository;

    @Transactional(readOnly = true)
    public List<PromptTemplate> findAll() {
        return promptTemplateRepository.findAll();
    }

    @Transactional(readOnly = true)
    public PromptTemplate findById(Long id) {
        return promptTemplateRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PromptTemplate not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public PromptTemplate findByCode(String code) {
        return promptTemplateRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("PromptTemplate not found with code: " + code));
    }

    @Transactional(readOnly = true)
    public PromptTemplate findActiveByCode(String code) {
        return promptTemplateRepository.findByCodeAndActive(code, true)
                .orElseThrow(() -> new RuntimeException("Active PromptTemplate not found with code: " + code));
    }

    @Transactional(readOnly = true)
    public List<PromptTemplate> findAllActive() {
        return promptTemplateRepository.findByActive(true);
    }

    @Transactional
    public PromptTemplate save(PromptTemplate template) {
        if (template.getId() == null && promptTemplateRepository.existsByCode(template.getCode())) {
            throw new RuntimeException("PromptTemplate with code '" + template.getCode() + "' already exists");
        }
        validateScopeAndOwner(template);
        return promptTemplateRepository.save(template);
    }

    @Transactional
    public PromptTemplate update(Long id, PromptTemplate updated) {
        PromptTemplate existing = findById(id);
        existing.setName(updated.getName());
        existing.setSystemPrompt(updated.getSystemPrompt());
        existing.setUserPromptTemplate(updated.getUserPromptTemplate());
        existing.setVersion(updated.getVersion());
        existing.setActive(updated.getActive());
        existing.setLeafCost(updated.getLeafCost() != null ? updated.getLeafCost() : PromptTemplate.DEFAULT_LEAF_COST);
        existing.setUseGoogleSearch(updated.getUseGoogleSearch() != null ? updated.getUseGoogleSearch() : false);
        existing.setUseUrlContext(updated.getUseUrlContext() != null ? updated.getUseUrlContext() : false);
        existing.setScope(updated.getScope() != null ? updated.getScope() : PromptTemplateScope.ALL);
        existing.setOwnerId(updated.getOwnerId());
        validateScopeAndOwner(existing);
        return promptTemplateRepository.save(existing);
    }

    @Transactional(readOnly = true)
    public int calculateLeafCost(List<PromptRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return 0;
        }

        Set<Long> templateIds = requests.stream()
                .map(PromptRequest::getPromptTemplateId)
                .collect(Collectors.toSet());

        Map<Long, PromptTemplate> templatesById = promptTemplateRepository.findAllById(templateIds).stream()
                .collect(Collectors.toMap(PromptTemplate::getId, template -> template, (left, right) -> left, HashMap::new));

        int total = 0;
        for (PromptRequest request : requests) {
            PromptTemplate template = templatesById.get(request.getPromptTemplateId());
            if (template == null) {
                throw new RuntimeException("PromptTemplate not found with id: " + request.getPromptTemplateId());
            }
            total += template.getLeafCost();
        }
        return total;
    }

    @Transactional
    public void deleteById(Long id) {
        findById(id);
        promptTemplateRepository.deleteById(id);
    }

    private void validateScopeAndOwner(PromptTemplate template) {
        PromptTemplateScope scope = template.getScope() != null ? template.getScope() : PromptTemplateScope.ALL;
        template.setScope(scope);
        if (scope == PromptTemplateScope.USER_SPECIFIC && template.getOwnerId() == null) {
            throw new RuntimeException("ownerId is required when scope is USER_SPECIFIC");
        }
        if (scope == PromptTemplateScope.ALL) {
            template.setOwnerId(null);
        }
    }
}
