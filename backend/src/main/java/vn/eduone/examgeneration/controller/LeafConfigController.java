package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.LeafConfig;
import vn.eduone.examgeneration.entity.SubscriptionPlan;
import vn.eduone.examgeneration.service.LeafConfigService;

import java.util.List;

/**
 * Admin-facing API to manage per-plan leaf configurations (remote config).
 *
 * Base path: /api/v1/leaf-configs
 */
@RestController
@RequestMapping("/api/v1/leaf-configs")
@RequiredArgsConstructor
public class LeafConfigController {

    private final LeafConfigService leafConfigService;

    @GetMapping
    public ResponseEntity<List<LeafConfig>> findAll() {
        return ResponseEntity.ok(leafConfigService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeafConfig> findById(@PathVariable Long id) {
        return ResponseEntity.ok(leafConfigService.findById(id));
    }

    @GetMapping("/plan/{plan}")
    public ResponseEntity<LeafConfig> findByPlan(@PathVariable SubscriptionPlan plan) {
        return ResponseEntity.ok(leafConfigService.findByPlan(plan));
    }

    @PostMapping
    public ResponseEntity<LeafConfig> create(@RequestBody LeafConfig config) {
        return ResponseEntity.ok(leafConfigService.save(config));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LeafConfig> update(@PathVariable Long id,
                                              @RequestBody LeafConfig config) {
        return ResponseEntity.ok(leafConfigService.update(id, config));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        leafConfigService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
