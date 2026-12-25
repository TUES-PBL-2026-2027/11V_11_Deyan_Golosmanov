package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Rating;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Scores a candidate from friends' ratings, weighted by taste similarity and shared title count.
 */
@Component
@Order(ScoringConstants.FRIEND_SCORER_ORDER)
public class FriendScorer implements Scorer {

    private static final Comparator<FriendContribution> BY_TRUST_DESCENDING = Comparator
            .comparingDouble((FriendContribution contribution) -> contribution.match().trust()).reversed()
            .thenComparing(FriendContribution::username);

    @Override
    public Optional<Signal> score(Candidate candidate, RecommendationContext context) {
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(context, "context");

        List<FriendContribution> contributions = collectContributions(candidate, context);
        if (contributions.isEmpty()) {
            return Optional.empty();
        }

        double totalTrust = 0.0;
        double weightedRatingSum = 0.0;
        for (FriendContribution contribution : contributions) {
            double trust = contribution.match().trust();
            totalTrust += trust;
            weightedRatingSum += trust * contribution.rating().value();
        }

        if (totalTrust <= 0.0) {
            return Optional.empty();
        }

        double friendRating = weightedRatingSum / totalTrust;
        double normalizedScore = Math.clamp(
                (friendRating - Rating.MIN) / ScoringConstants.RATING_SPAN,
                ScoringConstants.MIN_SCORE,
                ScoringConstants.MAX_SCORE);
        double weight = ScoringConstants.FRIEND_MAX_WEIGHT
                * totalTrust / (totalTrust + ScoringConstants.FRIEND_WEIGHT_PRIOR);

        contributions.sort(BY_TRUST_DESCENDING);
        List<String> reasons = contributions.stream()
                .map(this::formatReason)
                .toList();

        return Optional.of(new Signal(normalizedScore, weight, reasons));
    }

    TasteMatch measureTasteMatch(Map<MediaKey, Rating> userRatings, Map<MediaKey, Rating> friendRatings) {
        int sharedTitles = 0;
        double totalAbsoluteDifference = 0.0;

        for (Map.Entry<MediaKey, Rating> entry : userRatings.entrySet()) {
            Rating friendRating = friendRatings.get(entry.getKey());
            if (friendRating != null) {
                sharedTitles++;
                totalAbsoluteDifference += Math.abs(entry.getValue().value() - friendRating.value());
            }
        }

        if (sharedTitles == 0) {
            return new TasteMatch(0, 0.0, 0.0);
        }

        double averageDifference = totalAbsoluteDifference / sharedTitles;
        double similarity = 1.0 - averageDifference / ScoringConstants.RATING_SPAN;
        double trust = similarity * sharedTitles / (sharedTitles + ScoringConstants.FRIEND_TRUST_PRIOR_TITLES);
        return new TasteMatch(sharedTitles, similarity, trust);
    }

    private List<FriendContribution> collectContributions(Candidate candidate, RecommendationContext context) {
        List<FriendContribution> contributions = new ArrayList<>();
        for (FriendRatings friend : context.friends()) {
            Rating candidateRating = friend.ratings().get(candidate.key());
            if (candidateRating == null) {
                continue;
            }
            TasteMatch match = measureTasteMatch(context.userRatings(), friend.ratings());
            if (match.trust() > 0.0) {
                contributions.add(new FriendContribution(friend.username(), candidateRating, match));
            }
        }
        return contributions;
    }

    private String formatReason(FriendContribution contribution) {
        String ratingText = contribution.rating().value() + "/" + Rating.MAX;
        TasteMatch match = contribution.match();
        if (match.sharedTitles() >= ScoringConstants.MIN_SHARED_TITLES_FOR_MATCH_PERCENT) {
            long matchPercent = Math.round(match.similarity() * ScoringConstants.PERCENT_SCALE);
            return contribution.username() + " (" + matchPercent + "% taste match) rated it " + ratingText;
        }
        return contribution.username() + " rated it " + ratingText;
    }

    record TasteMatch(int sharedTitles, double similarity, double trust) {
    }

    private record FriendContribution(String username, Rating rating, TasteMatch match) {
    }
}
