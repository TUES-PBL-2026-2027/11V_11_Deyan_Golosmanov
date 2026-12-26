package bg.tues.sceneit.controller;

import bg.tues.sceneit.service.RecommendedTitle;

import java.util.List;

/**
 * @param score how well the title fits the user, from 0 to 1
 */
public record RecommendationResponse(MediaSummaryResponse media, double score, List<String> reasons) {

    public static RecommendationResponse from(RecommendedTitle recommendedTitle) {
        return new RecommendationResponse(
                MediaSummaryResponse.from(recommendedTitle.media()),
                recommendedTitle.score(),
                recommendedTitle.reasons());
    }
}
