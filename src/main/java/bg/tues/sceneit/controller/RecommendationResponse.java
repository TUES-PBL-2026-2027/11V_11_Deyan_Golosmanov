package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.recommendation.Recommendation;

import java.util.List;

/**
 * @param score how well the title fits the user, from 0 to 1
 */
public record RecommendationResponse(int tmdbId, MediaType type, String title, double score, List<String> reasons) {

    public static RecommendationResponse from(Recommendation recommendation) {
        return new RecommendationResponse(
                recommendation.key().tmdbId(),
                recommendation.key().type(),
                recommendation.title(),
                recommendation.score(),
                recommendation.reasons());
    }
}
