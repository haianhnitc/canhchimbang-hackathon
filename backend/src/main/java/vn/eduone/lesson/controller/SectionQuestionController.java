package vn.eduone.lesson.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.lesson.dto.SectionQuestionResponseDTO;
import vn.eduone.lesson.service.SectionQuestionService;

import java.util.List;
import java.util.UUID;

/**
 * Quiz questions are AI-generated, not manually authored — no create/update
 * endpoints, just read + clear. The bulk-import endpoint is temporarily
 * disabled below, waiting on the AI quiz-generation flow.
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

    /*
     * TODO: chờ luồng tạo đề từ AI. Endpoint import quiz text tạm khoá.
     * Khi AI service có endpoint tạo đề, mở lại (hoặc chuyển sang
     * POST .../questions/generate để BE tự gọi AI + parse + lưu).
     * Logic parse + lưu đã sẵn ở SectionQuestionService.importFromRaw + QuizTextParser.
     *
     * @PostMapping("/api/v1/sections/{sectionId}/questions/import")
     * public ResponseEntity<List<SectionQuestionResponseDTO>> importFromRaw(
     *         @PathVariable UUID sectionId, @Valid @RequestBody QuizImportRequestDTO request) {
     *     return ResponseEntity.ok(questionService.importFromRaw(sectionId, request).stream()
     *             .map(SectionQuestionResponseDTO::from)
     *             .toList());
     * }
     */

    @DeleteMapping("/api/v1/sections/{sectionId}/questions")
    public ResponseEntity<Void> deleteAll(@PathVariable UUID sectionId) {
        questionService.deleteAllForSection(sectionId);
        return ResponseEntity.noContent().build();
    }
}
