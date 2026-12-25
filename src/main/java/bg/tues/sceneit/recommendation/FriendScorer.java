package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Rating;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
        List<FriendContribution> contributions = collectContributions(candidate, context);
        if (contributions.isEmpty()) {
            return Optional.empty();
        }

        double totalTrust = sumTrust(contributions);
        double friendRating = weightedRating(contributions, totalTrust);
        double normalizedScore = normalizeRating(friendRating);
        double weight = trustWeight(totalTrust);

        return Optional.of(new Signal(normalizedScore, weight, buildReasons(contributions)));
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

    private double sumTrust(List<FriendContribution> contributions) {
        double total = 0.0;
        for (FriendContribution contribution : contributions) {
            total += contribution.match().trust();
        }
        return total;
    }

    private double weightedRating(List<FriendContribution> contributions, double totalTrust) {
        double weightedSum = 0.0;
        for (FriendContribution contribution : contributions) {
            weightedSum += contribution.match().trust() * contribution.rating().value();
        }
        return weightedSum / totalTrust;
    }

    private double normalizeRating(double friendRating) {
        return Math.clamp(
                (friendRating - Rating.MIN) / ScoringConstants.RATING_SPAN,
                ScoringConstants.MIN_SCORE,
                ScoringConstants.MAX_SCORE);
    }

    private double trustWeight(double totalTrust) {
        return ScoringConstants.FRIEND_MAX_WEIGHT
                * totalTrust / (totalTrust + ScoringConstants.FRIEND_WEIGHT_PRIOR);
    }

    private List<String> buildReasons(List<FriendContribution> contributions) {
        return contributions.stream()
                .sorted(BY_TRUST_DESCENDING)
                .map(this::formatReason)
                .toList();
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
