package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.LeafCustomFeature;
import vn.eduone.examgeneration.service.LeafCustomFeatureService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/leaf-custom-features")
@RequiredArgsConstructor
public class LeafCustomFeatureController {

    private final LeafCustomFeatureService leafCustomFeatureService;

    @GetMapping
    public ResponseEntity<List<LeafCustomFeature>> findAll() {
        return ResponseEntity.ok(leafCustomFeatureService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeafCustomFeature> findById(@PathVariable Long id) {
        return ResponseEntity.ok(leafCustomFeatureService.findById(id));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<LeafCustomFeature> findByCode(@PathVariable String code) {
        return ResponseEntity.ok(leafCustomFeatureService.findByCode(code));
    }

    @PostMapping
    public ResponseEntity<LeafCustomFeature> create(@RequestBody LeafCustomFeature feature) {
        return ResponseEntity.ok(leafCustomFeatureService.save(feature));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LeafCustomFeature> update(@PathVariable Long id,
                                                    @RequestBody LeafCustomFeature feature) {
        return ResponseEntity.ok(leafCustomFeatureService.update(id, feature));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        leafCustomFeatureService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
