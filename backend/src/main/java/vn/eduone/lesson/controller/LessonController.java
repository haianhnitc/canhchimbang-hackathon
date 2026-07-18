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
        return ResponseEntity.ok(LessonResponseDTO.from(lessonService.create(request)));
    }

    @GetMapping
    public ResponseEntity<List<LessonResponseDTO>> list() {
        return ResponseEntity.ok(lessonService.list().stream()
                .map(LessonResponseDTO::from)
                .toList());
    }

    /** Lesson detail including its ordered sections (with video/slide URLs + quiz). */
    @GetMapping("/{id}")
    public ResponseEntity<LessonResponseDTO> get(@PathVariable UUID id) {
        return ResponseEntity.ok(lessonService.getDetail(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LessonResponseDTO> update(@PathVariable UUID id,
                                                    @Valid @RequestBody LessonRequestDTO request) {
        return ResponseEntity.ok(LessonResponseDTO.from(lessonService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        lessonService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
