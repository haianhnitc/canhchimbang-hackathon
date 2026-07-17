package vn.eduone.examgeneration.controller;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.BlueprintSectionPromptPlan;
import vn.eduone.examgeneration.service.BlueprintSectionPromptPlanService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/blueprint-prompt-plans")
@RequiredArgsConstructor
public class BlueprintSectionPromptPlanController {

    private final BlueprintSectionPromptPlanService planService;

    @GetMapping
    public ResponseEntity<List<BlueprintSectionPromptPlan>> findAll() {
        return ResponseEntity.ok(planService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BlueprintSectionPromptPlan> findById(@PathVariable Long id) {
        return ResponseEntity.ok(planService.findById(id));
    }

    @GetMapping("/blueprint/{blueprintId}")
    public ResponseEntity<List<BlueprintSectionPromptPlan>> findByBlueprint(
            @PathVariable Long blueprintId) {
        return ResponseEntity.ok(planService.findByBlueprintId(blueprintId));
    }

    @GetMapping("/blueprint/{blueprintId}/active")
    public ResponseEntity<List<BlueprintSectionPromptPlan>> findActiveOrdered(
            @PathVariable Long blueprintId) {
        return ResponseEntity.ok(planService.findActivePlansByBlueprintOrdered(blueprintId));
    }

    @GetMapping("/blueprint/{blueprintId}/section/{sectionId}")
    public ResponseEntity<List<BlueprintSectionPromptPlan>> findByBlueprintAndSection(
            @PathVariable Long blueprintId,
            @PathVariable Long sectionId) {
        return ResponseEntity.ok(planService.findByBlueprintIdAndSectionId(blueprintId, sectionId));
    }

    @PostMapping
    public ResponseEntity<BlueprintSectionPromptPlan> create(@RequestBody CreatePlanRequest req) {
        return ResponseEntity.ok(planService.save(
                req.getBlueprintId(), req.getSectionId(), req.getPromptTemplateId(),
                req.getExecutionOrder(), req.getRepeatCount(), req.getPurpose(), req.getActive()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BlueprintSectionPromptPlan> update(@PathVariable Long id,
                                                              @RequestBody UpdatePlanRequest req) {
        return ResponseEntity.ok(planService.update(
                id, req.getExecutionOrder(), req.getRepeatCount(), req.getPurpose(), req.getActive()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        planService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Inline request bodies ────────────────────────────────────────────────

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class CreatePlanRequest {
        private Long blueprintId;
        private Long sectionId;
        private Long promptTemplateId;
        private Integer executionOrder;
        private Integer repeatCount;
        private String purpose;
        private Boolean active;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class UpdatePlanRequest {
        private Integer executionOrder;
        private Integer repeatCount;
        private String purpose;
        private Boolean active;
    }
}
