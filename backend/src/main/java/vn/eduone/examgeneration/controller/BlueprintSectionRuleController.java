package vn.eduone.examgeneration.controller;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.BlueprintSectionRule;
import vn.eduone.examgeneration.service.BlueprintSectionRuleService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/blueprint-section-rules")
@RequiredArgsConstructor
public class BlueprintSectionRuleController {

    private final BlueprintSectionRuleService service;

    @GetMapping
    public ResponseEntity<List<BlueprintSectionRule>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BlueprintSectionRule> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/blueprint/{blueprintId}")
    public ResponseEntity<List<BlueprintSectionRule>> findByBlueprint(
            @PathVariable Long blueprintId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(service.findByBlueprintId(blueprintId, activeOnly));
    }

    @PostMapping
    public ResponseEntity<BlueprintSectionRule> create(@RequestBody CreateRequest request) {
        BlueprintSectionRule payload = BlueprintSectionRule.builder()
                .displayOrder(request.getDisplayOrder())
                .requiredSection(request.getRequiredSection())
                .minSubjectsToChoose(request.getMinSubjectsToChoose())
                .maxSubjectsToChoose(request.getMaxSubjectsToChoose())
                .fullQuestionCount(request.getFullQuestionCount())
                .placementQuestionCount(request.getPlacementQuestionCount())
                .active(request.getActive())
                .build();
        return ResponseEntity.ok(service.create(request.getBlueprintId(), request.getSectionId(), payload));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BlueprintSectionRule> update(@PathVariable Long id, @RequestBody UpdateRequest request) {
        BlueprintSectionRule payload = BlueprintSectionRule.builder()
                .displayOrder(request.getDisplayOrder())
                .requiredSection(request.getRequiredSection())
                .minSubjectsToChoose(request.getMinSubjectsToChoose())
                .maxSubjectsToChoose(request.getMaxSubjectsToChoose())
                .fullQuestionCount(request.getFullQuestionCount())
                .placementQuestionCount(request.getPlacementQuestionCount())
                .active(request.getActive())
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
        private Long blueprintId;
        private Long sectionId;
        private Integer displayOrder;
        private Boolean requiredSection;
        private Integer minSubjectsToChoose;
        private Integer maxSubjectsToChoose;
        private Integer fullQuestionCount;
        private Integer placementQuestionCount;
        private Boolean active;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        private Integer displayOrder;
        private Boolean requiredSection;
        private Integer minSubjectsToChoose;
        private Integer maxSubjectsToChoose;
        private Integer fullQuestionCount;
        private Integer placementQuestionCount;
        private Boolean active;
    }
}
