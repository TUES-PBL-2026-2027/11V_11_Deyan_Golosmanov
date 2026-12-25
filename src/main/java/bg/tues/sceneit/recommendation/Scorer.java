package bg.tues.sceneit.recommendation;

import java.util.Optional;

/**
 * Strategy for scoring a candidate title from one perspective.
 */
public interface Scorer {

    /**
     * Computes a score signal for {@code candidate}, or empty if this scorer has no evidence for it.
     */
    Optional<Signal> score(Candidate candidate, RecommendationContext context);
}
