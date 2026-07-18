package vn.eduone.lesson.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.lesson.dto.QuizImportRequestDTO;
import vn.eduone.lesson.dto.SectionQuestionRequestDTO;
import vn.eduone.lesson.dto.SectionQuestionResponseDTO;
import vn.eduone.lesson.service.SectionQuestionService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/section-questions")
@RequiredArgsConstructor
public class SectionQuestionController {

    private final SectionQuestionService questionService;

    @PostMapping
    public ResponseEntity<SectionQuestionResponseDTO> create(
            @Valid @RequestBody SectionQuestionRequestDTO request) {
        return ResponseEntity.ok(SectionQuestionResponseDTO.from(questionService.create(request)));
    }

    @GetMapping
    public ResponseEntity<List<SectionQuestionResponseDTO>> listBySection(@RequestParam UUID sectionId) {
        return ResponseEntity.ok(questionService.listBySection(sectionId).stream()
                .map(SectionQuestionResponseDTO::from)
                .toList());
    }

    @PutMapping("/{id}")
    public ResponseEntity<SectionQuestionResponseDTO> update(
            @PathVariable UUID id, @Valid @RequestBody SectionQuestionRequestDTO request) {
        return ResponseEntity.ok(SectionQuestionResponseDTO.from(questionService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        questionService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Bulk-import quiz questions for a section from the raw AI quiz text
     * (#Question / #Option / #Answer blocks).
     */
    @PostMapping("/import")
    public ResponseEntity<List<SectionQuestionResponseDTO>> importFromRaw(
            @Valid @RequestBody QuizImportRequestDTO request) {
        return ResponseEntity.ok(questionService.importFromRaw(request).stream()
                .map(SectionQuestionResponseDTO::from)
                .toList());
    }
}
