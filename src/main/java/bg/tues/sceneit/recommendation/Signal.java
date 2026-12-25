package bg.tues.sceneit.recommendation;

import java.util.List;
import java.util.Objects;

/**
 * One scorer's contribution for a candidate title.
 *
 * @param score   normalized score in [0, 1]
 * @param weight  positive weight used when combining signals
 * @param reasons human-readable explanations for this signal, possibly empty
 */
public record Signal(double score, double weight, List<String> reasons) {

    public Signal {
        if (!Double.isFinite(score)
                || score < ScoringConstants.MIN_SCORE
                || score > ScoringConstants.MAX_SCORE) {
            throw new IllegalArgumentException("score must be between 0 and 1");
        }
        if (!Double.isFinite(weight) || weight <= 0.0) {
            throw new IllegalArgumentException("weight must be positive");
        }
        Objects.requireNonNull(reasons, "reasons");
        reasons = List.copyOf(reasons);
    }
}
