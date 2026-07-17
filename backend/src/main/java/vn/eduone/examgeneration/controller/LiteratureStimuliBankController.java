package vn.eduone.examgeneration.controller;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.LiteratureStimuliBank;
import vn.eduone.examgeneration.entity.LiteratureStimulusType;
import vn.eduone.examgeneration.service.LiteratureStimuliBankService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/literature-stimuli-bank")
@RequiredArgsConstructor
public class LiteratureStimuliBankController {

    private final LiteratureStimuliBankService service;

    @GetMapping
    public ResponseEntity<List<LiteratureStimuliBank>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LiteratureStimuliBank> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    public ResponseEntity<LiteratureStimuliBank> create(@RequestBody UpsertRequest request) {
        return ResponseEntity.ok(service.create(request.getAuthorId(), map(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LiteratureStimuliBank> update(@PathVariable Long id, @RequestBody UpsertRequest request) {
        return ResponseEntity.ok(service.update(id, request.getAuthorId(), map(request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private LiteratureStimuliBank map(UpsertRequest request) {
        return LiteratureStimuliBank.builder()
                .name(request.getName())
                .content(request.getContent())
                .url(request.getUrl())
                .type(request.getType())
                .notes(request.getNotes())
                .build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpsertRequest {
        private Long authorId;
        private String name;
        private String content;
        private String url;
        private LiteratureStimulusType type;
        private Object notes;
    }
}
