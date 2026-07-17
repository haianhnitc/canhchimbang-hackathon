package vn.eduone.examgeneration.controller;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.LiteratureAuthorBank;
import vn.eduone.examgeneration.service.LiteratureAuthorBankService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/literature-authors")
@RequiredArgsConstructor
public class LiteratureAuthorBankController {

    private final LiteratureAuthorBankService service;

    @GetMapping
    public ResponseEntity<List<LiteratureAuthorBank>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LiteratureAuthorBank> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    public ResponseEntity<LiteratureAuthorBank> create(@RequestBody UpsertRequest request) {
        return ResponseEntity.ok(service.create(map(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LiteratureAuthorBank> update(@PathVariable Long id, @RequestBody UpsertRequest request) {
        return ResponseEntity.ok(service.update(id, map(request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private LiteratureAuthorBank map(UpsertRequest request) {
        return LiteratureAuthorBank.builder()
                .penName(request.getPenName())
                .realName(request.getRealName())
                .country(request.getCountry())
                .period(request.getPeriod())
                .url(request.getUrl())
                .build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpsertRequest {
        private String penName;
        private String realName;
        private String country;
        private String period;
        private String url;
    }
}
