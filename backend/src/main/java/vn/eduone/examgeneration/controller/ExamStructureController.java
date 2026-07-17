package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.dto.examstructure.BuildExamPlanRequestDTO;
import vn.eduone.examgeneration.dto.examstructure.BuildExamPlanResponseDTO;
import vn.eduone.examgeneration.dto.examstructure.ExamStructureResponseDTO;
import vn.eduone.examgeneration.service.ExamStructureService;

@RestController
@RequestMapping("/api/v1/exam-structures")
@RequiredArgsConstructor
public class ExamStructureController {

    private final ExamStructureService service;

    @GetMapping("/blueprint/{blueprintId}")
    public ResponseEntity<ExamStructureResponseDTO> getBlueprintStructure(
            @PathVariable Long blueprintId,
            @RequestParam(defaultValue = "true") boolean activeOnly) {
        return ResponseEntity.ok(service.getStructure(blueprintId, activeOnly));
    }

    @PostMapping("/build-plan")
    public ResponseEntity<BuildExamPlanResponseDTO> buildPlan(@RequestBody BuildExamPlanRequestDTO request) {
        return ResponseEntity.ok(service.buildPlan(request));
    }
}
