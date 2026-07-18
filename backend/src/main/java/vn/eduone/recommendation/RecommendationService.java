package vn.eduone.recommendation;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import vn.eduone.recommendation.RecommendationModels.GenerateRequest;

/**
 * Onboarding recommendation: forward the raw survey text to the AI and return
 * the structured study-plan recommendation. Nothing is persisted — both the
 * survey answers and the recommendation are transient (the survey is taken once
 * at signup and the result is shown, not stored).
 */
@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final RecommendationClient recommendationClient;

    public JsonNode recommend(String surveyText) {
        if (surveyText == null || surveyText.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "surveyText is required");
        }
        return recommendationClient.generate(
                GenerateRequest.builder().surveyText(surveyText).build());
    }
}
