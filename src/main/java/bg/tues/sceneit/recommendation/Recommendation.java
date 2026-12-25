package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.MediaKey;

import java.util.List;
import java.util.Objects;

/**
 * A ranked recommendation produced by {@link RecommendationEngine}.
 */
public record Recommendation(MediaKey key, String title, double score, List<String> reasons) {

    public Recommendation {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        if (title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (!Double.isFinite(score)
                || score < ScoringConstants.MIN_SCORE
                || score > ScoringConstants.MAX_SCORE) {
            throw new IllegalArgumentException("score must be between 0 and 1");
        }
        Objects.requireNonNull(reasons, "reasons");
        reasons = List.copyOf(reasons);
    }
}
