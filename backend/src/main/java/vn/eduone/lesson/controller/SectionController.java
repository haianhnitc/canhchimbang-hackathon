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
@RequestMapping("/api/v1/sections")
@RequiredArgsConstructor
public class SectionController {

    private final SectionService sectionService;

    @PostMapping
    public ResponseEntity<SectionResponseDTO> create(@Valid @RequestBody SectionRequestDTO request) {
        return ResponseEntity.ok(sectionService.toDetailDTO(sectionService.create(request)));
    }

    /** List sections of a lesson (detail form: video/slide URLs + quiz). */
    @GetMapping
    public ResponseEntity<List<SectionResponseDTO>> listByLesson(@RequestParam UUID lessonId) {
        return ResponseEntity.ok(sectionService.listByLesson(lessonId).stream()
                .map(sectionService::toDetailDTO)
                .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SectionResponseDTO> get(@PathVariable UUID id) {
        return ResponseEntity.ok(sectionService.toDetailDTO(sectionService.getOrThrow(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SectionResponseDTO> update(@PathVariable UUID id,
                                                     @Valid @RequestBody SectionRequestDTO request) {
        return ResponseEntity.ok(sectionService.toDetailDTO(sectionService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        sectionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
