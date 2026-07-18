package vn.eduone.recommendation.controller;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.eduone.recommendation.RecommendationService;
import vn.eduone.recommendation.dto.GenerateRecommendationRequestDTO;
import vn.eduone.recommendation.dto.RecommendationResponseDTO;

/**
 * Onboarding recommendation: the frontend posts the raw survey text, the backend
 * forwards it to the AI and returns the structured study plan. Synchronous, and
 * nothing is persisted.
 */
@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @PostMapping("/generate")
    public ResponseEntity<RecommendationResponseDTO> generate(
            @Valid @RequestBody GenerateRecommendationRequestDTO request) {

        JsonNode data = recommendationService.recommend(request.getSurveyText());
        return ResponseEntity.ok(RecommendationResponseDTO.builder()
                .statusCode(200)
                .message("success")
                .data(data)
                .build());
    }
}
