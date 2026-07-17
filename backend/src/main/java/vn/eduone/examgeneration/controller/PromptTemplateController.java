package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.service.PromptTemplateService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/prompt-templates")
@RequiredArgsConstructor
public class PromptTemplateController {

    private final PromptTemplateService promptTemplateService;

    @GetMapping
    public ResponseEntity<List<PromptTemplate>> findAll() {
        return ResponseEntity.ok(promptTemplateService.findAll());
    }

    @GetMapping("/active")
    public ResponseEntity<List<PromptTemplate>> findAllActive() {
        return ResponseEntity.ok(promptTemplateService.findAllActive());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PromptTemplate> findById(@PathVariable Long id) {
        return ResponseEntity.ok(promptTemplateService.findById(id));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<PromptTemplate> findByCode(@PathVariable String code) {
        return ResponseEntity.ok(promptTemplateService.findByCode(code));
    }

    @GetMapping("/code/{code}/active")
    public ResponseEntity<PromptTemplate> findActiveByCode(@PathVariable String code) {
        return ResponseEntity.ok(promptTemplateService.findActiveByCode(code));
    }

    @PostMapping
    public ResponseEntity<PromptTemplate> create(@RequestBody PromptTemplate template) {
        return ResponseEntity.ok(promptTemplateService.save(template));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PromptTemplate> update(@PathVariable Long id,
                                                  @RequestBody PromptTemplate template) {
        return ResponseEntity.ok(promptTemplateService.update(id, template));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        promptTemplateService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
