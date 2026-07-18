package vn.eduone.lesson.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.lesson.dto.GenerateQuizRequestDTO;
import vn.eduone.lesson.dto.SectionQuestionResponseDTO;
import vn.eduone.lesson.service.SectionQuestionService;

import java.util.List;
import java.util.UUID;

/**
 * Quiz questions are AI-generated, not manually authored. One-click generation
 * ({@code POST .../generate}) has the backend call the AI, parse its output, and
 * replace the section's questions; plus read + clear.
 */
@RestController
@RequiredArgsConstructor
public class SectionQuestionController {

    private final SectionQuestionService questionService;

    @GetMapping("/api/v1/sections/{sectionId}/questions")
    public ResponseEntity<List<SectionQuestionResponseDTO>> listBySection(@PathVariable UUID sectionId) {
        return ResponseEntity.ok(questionService.listBySection(sectionId).stream()
                .map(SectionQuestionResponseDTO::from)
                .toList());
    }

    /**
     * One-click quiz generation: the backend derives the topic from the section,
     * calls the AI quiz flow, parses the result, and replaces the section's
     * questions. Synchronous — returns the saved questions.
     */
    @PostMapping("/api/v1/sections/{sectionId}/questions/generate")
    public ResponseEntity<List<SectionQuestionResponseDTO>> generate(
            @PathVariable UUID sectionId,
            @Valid @RequestBody(required = false) GenerateQuizRequestDTO request) {

        GenerateQuizRequestDTO effective = request != null ? request : new GenerateQuizRequestDTO();
        return ResponseEntity.ok(questionService.generateForSection(sectionId, effective).stream()
                .map(SectionQuestionResponseDTO::from)
                .toList());
    }

    @DeleteMapping("/api/v1/sections/{sectionId}/questions")
    public ResponseEntity<Void> deleteAll(@PathVariable UUID sectionId) {
        questionService.deleteAllForSection(sectionId);
        return ResponseEntity.noContent().build();
    }
}
