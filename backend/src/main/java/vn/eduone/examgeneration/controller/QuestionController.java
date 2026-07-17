package vn.eduone.examgeneration.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.eduone.examgeneration.dto.response.QuestionResponseDTO;
import vn.eduone.examgeneration.entity.Question;
import vn.eduone.examgeneration.service.QuestionService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @GetMapping
    public ResponseEntity<List<Question>> findAll() {
        return ResponseEntity.ok(questionService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Question> findById(@PathVariable Integer id) {
        return ResponseEntity.ok(questionService.findById(id));
    }

    @GetMapping("/subject/{subject}")
    public ResponseEntity<List<Question>> findBySubject(@PathVariable String subject) {
        return ResponseEntity.ok(questionService.findBySubject(subject));
    }

    @GetMapping("/subject/{subject}/type/{type}")
    public ResponseEntity<List<Question>> findBySubjectAndType(@PathVariable String subject,
                                                                @PathVariable String type) {
        return ResponseEntity.ok(questionService.findBySubjectAndType(subject, type));
    }

    @GetMapping("/stimulus/{stimulusId}")
    public ResponseEntity<List<Question>> findByStimulusId(@PathVariable String stimulusId) {
        return ResponseEntity.ok(questionService.findByStimulusId(stimulusId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        questionService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping({"/random-by-section", "/random-by-selection"})
    public ResponseEntity<List<QuestionResponseDTO>> randomBySection(
            @RequestBody RandomBySectionRequest request) {
        List<QuestionResponseDTO> questions = questionService.findRandomByExamSectionCode(
                request.getExamSectionCode(),
                request.getQuestionType(),
                request.getAmount(),
                request.getBlacklist());
        return ResponseEntity.ok(questions);
    }

    @lombok.Data
    public static class RandomBySectionRequest {
        private String examSectionCode;
        private String questionType;
        private int amount;
        private List<String> blacklist;
    }
}
