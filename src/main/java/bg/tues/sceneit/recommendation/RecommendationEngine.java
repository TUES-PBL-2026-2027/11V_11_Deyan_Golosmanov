package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.MediaKey;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Combines signals from all configured {@link Scorer} strategies and ranks unlogged candidates.
 */
@Component
public class RecommendationEngine {

    private static final Comparator<Recommendation> RANK_ORDER = Comparator
            .comparingDouble(Recommendation::score).reversed()
            .thenComparing(Recommendation::title)
            .thenComparing(recommendation -> recommendation.key().type())
            .thenComparingInt(recommendation -> recommendation.key().tmdbId());

    private final List<Scorer> scorers;

    public RecommendationEngine(List<Scorer> scorers) {
        Objects.requireNonNull(scorers, "scorers");
        this.scorers = List.copyOf(scorers);
    }

    /**
     * Scores and ranks eligible candidates from highest score to lowest.
     * Already logged titles, duplicate keys, and candidates with no signals are omitted.
     */
    public List<Recommendation> recommend(List<Candidate> candidates, RecommendationContext context) {
        Objects.requireNonNull(candidates, "candidates");
        Objects.requireNonNull(context, "context");

        Set<MediaKey> seenKeys = new HashSet<>();
        List<Recommendation> recommendations = new ArrayList<>();

        for (Candidate candidate : candidates) {
            Objects.requireNonNull(candidate, "candidate");
            if (!seenKeys.add(candidate.key()) || context.hasLogged(candidate.key())) {
                continue;
            }
            scoreCandidate(candidate, context).ifPresent(recommendations::add);
        }

        recommendations.sort(RANK_ORDER);
        return List.copyOf(recommendations);
    }

    private Optional<Recommendation> scoreCandidate(Candidate candidate, RecommendationContext context) {
        double weightedScoreSum = 0.0;
        double totalWeight = 0.0;
        List<String> reasons = new ArrayList<>();

        for (Scorer scorer : scorers) {
            Optional<Signal> maybeSignal = scorer.score(candidate, context);
            if (maybeSignal.isPresent()) {
                Signal signal = maybeSignal.get();
                weightedScoreSum += signal.weight() * signal.score();
                totalWeight += signal.weight();
                reasons.addAll(signal.reasons());
            }
        }

        if (totalWeight <= 0.0) {
            return Optional.empty();
        }

        double finalScore = Math.clamp(
                weightedScoreSum / totalWeight,
                ScoringConstants.MIN_SCORE,
                ScoringConstants.MAX_SCORE);
        return Optional.of(new Recommendation(candidate.key(), candidate.title(), finalScore, reasons));
    }
}
