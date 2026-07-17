package vn.eduone.examgeneration.controller;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.entity.PromptTemplate;
import vn.eduone.examgeneration.entity.SubjectQuestionTypeConfig;
import vn.eduone.examgeneration.service.SubjectQuestionTypeConfigService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/subject-question-type-configs")
@RequiredArgsConstructor
public class SubjectQuestionTypeConfigController {

    private final SubjectQuestionTypeConfigService service;

    @GetMapping
    public ResponseEntity<List<SubjectQuestionTypeConfig>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubjectQuestionTypeConfig> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/subject-config/{subjectConfigId}")
    public ResponseEntity<List<SubjectQuestionTypeConfig>> findBySubjectConfig(
            @PathVariable Long subjectConfigId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(service.findBySubjectConfig(subjectConfigId, activeOnly));
    }

    @PostMapping
    public ResponseEntity<SubjectQuestionTypeConfig> create(@RequestBody CreateRequest request) {
        SubjectQuestionTypeConfig payload = SubjectQuestionTypeConfig.builder()
                .code(request.getCode())
                .name(request.getName())
                .displayOrder(request.getDisplayOrder())
                .active(request.getActive())
                .build();
        return ResponseEntity.ok(service.create(request.getSubjectConfigId(), request.getPromptTemplateId(), payload));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SubjectQuestionTypeConfig> update(@PathVariable Long id, @RequestBody UpdateRequest request) {
        SubjectQuestionTypeConfig payload = SubjectQuestionTypeConfig.builder()
                .code(request.getCode())
                .name(request.getName())
                .displayOrder(request.getDisplayOrder())
                .active(request.getActive())
                .promptTemplate(PromptTemplate.builder().id(request.getPromptTemplateId()).build())
                .build();
        return ResponseEntity.ok(service.update(id, payload));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        private Long subjectConfigId;
        private String code;
        private String name;
        private Long promptTemplateId;
        private Integer displayOrder;
        private Boolean active;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        private String code;
        private String name;
        private Long promptTemplateId;
        private Integer displayOrder;
        private Boolean active;
    }
}
