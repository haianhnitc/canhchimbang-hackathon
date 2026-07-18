package vn.eduone.lesson.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.lesson.dto.SectionRequestDTO;
import vn.eduone.lesson.dto.SectionResponseDTO;
import vn.eduone.lesson.service.SectionService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SectionController {

    private final SectionService sectionService;

    @PostMapping("/api/v1/lessons/{lessonId}/sections")
    public ResponseEntity<SectionResponseDTO> create(@PathVariable UUID lessonId,
                                                      @Valid @RequestBody SectionRequestDTO request) {
        return ResponseEntity.ok(sectionService.toDetailDTO(sectionService.create(lessonId, request)));
    }

    /** Sections of a lesson (video/slide URLs + quiz). */
    @GetMapping("/api/v1/lessons/{lessonId}/sections")
    public ResponseEntity<List<SectionResponseDTO>> listByLesson(@PathVariable UUID lessonId) {
        return ResponseEntity.ok(sectionService.listByLesson(lessonId));
    }

    @DeleteMapping("/api/v1/sections/{sectionId}")
    public ResponseEntity<Void> delete(@PathVariable UUID sectionId) {
        sectionService.delete(sectionId);
        return ResponseEntity.noContent().build();
    }
}
