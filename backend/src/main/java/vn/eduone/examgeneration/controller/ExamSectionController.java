package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.ExamSection;
import vn.eduone.examgeneration.service.ExamSectionService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exam-sections")
@RequiredArgsConstructor
public class ExamSectionController {

    private final ExamSectionService examSectionService;

    @GetMapping
    public ResponseEntity<List<ExamSection>> findAll() {
        return ResponseEntity.ok(examSectionService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExamSection> findById(@PathVariable Long id) {
        return ResponseEntity.ok(examSectionService.findById(id));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<ExamSection> findByCode(@PathVariable String code) {
        return ResponseEntity.ok(examSectionService.findByCode(code));
    }

    @PostMapping
    public ResponseEntity<ExamSection> create(@RequestBody ExamSection section) {
        return ResponseEntity.ok(examSectionService.save(section));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExamSection> update(@PathVariable Long id,
                                               @RequestBody ExamSection section) {
        return ResponseEntity.ok(examSectionService.update(id, section));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        examSectionService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
