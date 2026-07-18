package vn.eduone.lesson.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.lesson.dto.LessonRequestDTO;
import vn.eduone.lesson.dto.LessonResponseDTO;
import vn.eduone.lesson.service.LessonService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
public class LessonController {

    private final LessonService lessonService;

    @PostMapping
    public ResponseEntity<LessonResponseDTO> create(@Valid @RequestBody LessonRequestDTO request) {
        LessonResponseDTO dto = LessonResponseDTO.from(lessonService.create(request));
        dto.setSections(List.of());   // freshly created lesson has no sections yet
        return ResponseEntity.ok(dto);
    }

    /** All lessons, each with its ordered sections (video/slide URLs + quiz). */
    @GetMapping
    public ResponseEntity<List<LessonResponseDTO>> list() {
        return ResponseEntity.ok(lessonService.list());
    }

    @DeleteMapping("/{lessonId}")
    public ResponseEntity<Void> delete(@PathVariable UUID lessonId) {
        lessonService.delete(lessonId);
        return ResponseEntity.noContent().build();
    }
}
