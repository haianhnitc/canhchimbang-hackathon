package vn.eduone.examgeneration.controller;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.entity.SectionSubjectConfig;
import vn.eduone.examgeneration.service.SectionSubjectConfigService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/section-subject-configs")
@RequiredArgsConstructor
public class SectionSubjectConfigController {

    private final SectionSubjectConfigService service;

    @GetMapping
    public ResponseEntity<List<SectionSubjectConfig>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SectionSubjectConfig> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/section-rule/{sectionRuleId}")
    public ResponseEntity<List<SectionSubjectConfig>> findBySectionRule(
            @PathVariable Long sectionRuleId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(service.findBySectionRule(sectionRuleId, activeOnly));
    }

    @PostMapping
    public ResponseEntity<SectionSubjectConfig> create(@RequestBody CreateRequest request) {
        SectionSubjectConfig payload = SectionSubjectConfig.builder()
                .code(request.getCode())
                .name(request.getName())
                .displayOrder(request.getDisplayOrder())
                .practiceLeafCost(request.getPracticeLeafCost())
                .defaultSelected(request.getDefaultSelected())
                .active(request.getActive())
                .build();
        return ResponseEntity.ok(service.create(request.getSectionRuleId(), request.getBasePromptTemplateId(), payload));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SectionSubjectConfig> update(@PathVariable Long id, @RequestBody UpdateRequest request) {
        SectionSubjectConfig payload = SectionSubjectConfig.builder()
                .code(request.getCode())
                .name(request.getName())
                .displayOrder(request.getDisplayOrder())
                .practiceLeafCost(request.getPracticeLeafCost())
                .defaultSelected(request.getDefaultSelected())
                .active(request.getActive())
                .basePromptTemplate(PromptTemplate.builder().id(request.getBasePromptTemplateId()).build())
                .build();
        return ResponseEntity.ok(service.update(id, payload));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        private Long sectionRuleId;
        private String code;
        private String name;
        private Long basePromptTemplateId;
        private Integer displayOrder;
        private Integer practiceLeafCost;
        private Boolean defaultSelected;
        private Boolean active;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        private String code;
        private String name;
        private Long basePromptTemplateId;
        private Integer displayOrder;
        private Integer practiceLeafCost;
        private Boolean defaultSelected;
        private Boolean active;
    }
}
