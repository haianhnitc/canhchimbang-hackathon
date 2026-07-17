package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.eduone.examgeneration.dto.createflow.ExamModeOptionDTO;
import vn.eduone.examgeneration.dto.createflow.ExamTypeOptionDTO;
import vn.eduone.examgeneration.service.CreateExamFlowService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/create-exam-flow")
@RequiredArgsConstructor
public class CreateExamFlowController {

    private final CreateExamFlowService createExamFlowService;

    @GetMapping("/exam-types")
    public ResponseEntity<List<ExamTypeOptionDTO>> examTypes() {
        return ResponseEntity.ok(createExamFlowService.getExamTypes());
    }

    @GetMapping("/modes")
    public ResponseEntity<List<ExamModeOptionDTO>> modes(@RequestParam(required = false) Long blueprintId) {
        return ResponseEntity.ok(createExamFlowService.getModes(blueprintId));
    }
}
