package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.PublicRating;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Scores a candidate from its TMDB rating using a Bayesian average to dampen low vote counts.
 */
@Component
@Order(ScoringConstants.PUBLIC_SCORER_ORDER)
public class PublicScorer implements Scorer {

    @Override
    public Optional<Signal> score(Candidate candidate, RecommendationContext context) {
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(context, "context");

        PublicRating publicRating = candidate.publicRating();
        if (publicRating == null || publicRating.voteCount() == 0) {
            return Optional.empty();
        }

        double adjustedRating = bayesianRating(publicRating, context.averagePublicRating());
        double normalizedScore = Math.clamp(
                adjustedRating / ScoringConstants.PUBLIC_RATING_MAX,
                ScoringConstants.MIN_SCORE,
                ScoringConstants.MAX_SCORE);
        String reason = String.format(Locale.ROOT, "%.1f on TMDB", publicRating.average());

        return Optional.of(new Signal(normalizedScore, ScoringConstants.PUBLIC_WEIGHT, List.of(reason)));
    }

    double bayesianRating(PublicRating publicRating, double averagePublicRating) {
        double votes = publicRating.voteCount();
        double minVotes = ScoringConstants.PUBLIC_MIN_VOTES;
        return (votes / (votes + minVotes)) * publicRating.average()
                + (minVotes / (votes + minVotes)) * averagePublicRating;
    }
}
