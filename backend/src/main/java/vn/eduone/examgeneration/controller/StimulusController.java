package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.Stimulus;
import vn.eduone.examgeneration.service.StimulusService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/stimuli")
@RequiredArgsConstructor
public class StimulusController {

    private final StimulusService stimulusService;

    @GetMapping
    public ResponseEntity<List<Stimulus>> findAll() {
        return ResponseEntity.ok(stimulusService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Stimulus> findById(@PathVariable String id) {
        return ResponseEntity.ok(stimulusService.findById(id));
    }

    @GetMapping("/subject/{subject}")
    public ResponseEntity<List<Stimulus>> findBySubject(@PathVariable String subject) {
        return ResponseEntity.ok(stimulusService.findBySubject(subject));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        stimulusService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
