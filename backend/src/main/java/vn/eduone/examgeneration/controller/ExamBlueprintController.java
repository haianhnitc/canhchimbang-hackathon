package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.dto.createflow.ExamModeOptionDTO;
import vn.eduone.examgeneration.dto.createflow.ExamTypeOptionDTO;
import vn.eduone.examgeneration.entity.ExamBlueprint;
import vn.eduone.examgeneration.service.CreateExamFlowService;
import vn.eduone.examgeneration.service.ExamBlueprintService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exam-blueprints")
@RequiredArgsConstructor
public class ExamBlueprintController {

    private final ExamBlueprintService examBlueprintService;
    private final CreateExamFlowService createExamFlowService;

    @GetMapping
    public ResponseEntity<List<ExamBlueprint>> findAll() {
        return ResponseEntity.ok(examBlueprintService.findAll());
    }

    @GetMapping("/active")
    public ResponseEntity<List<ExamBlueprint>> findAllActive() {
        return ResponseEntity.ok(examBlueprintService.findAllActive());
    }

    @GetMapping("/exam-types")
    public ResponseEntity<List<ExamTypeOptionDTO>> getExamTypes() {
        return ResponseEntity.ok(createExamFlowService.getExamTypes());
    }

    @GetMapping("/modes")
    public ResponseEntity<List<ExamModeOptionDTO>> getModes(@RequestParam(required = false) Long blueprintId) {
        return ResponseEntity.ok(createExamFlowService.getModes(blueprintId));
    }

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<ExamBlueprint> findById(@PathVariable Long id) {
        return ResponseEntity.ok(examBlueprintService.findById(id));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<ExamBlueprint> findByCode(@PathVariable String code) {
        return ResponseEntity.ok(examBlueprintService.findByCode(code));
    }

    @PostMapping
    public ResponseEntity<ExamBlueprint> create(@RequestBody ExamBlueprint blueprint) {
        return ResponseEntity.ok(examBlueprintService.save(blueprint));
    }

    @PutMapping("/{id:\\d+}")
    public ResponseEntity<ExamBlueprint> update(@PathVariable Long id,
                                                 @RequestBody ExamBlueprint blueprint) {
        return ResponseEntity.ok(examBlueprintService.update(id, blueprint));
    }

    @DeleteMapping("/{id:\\d+}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        examBlueprintService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
