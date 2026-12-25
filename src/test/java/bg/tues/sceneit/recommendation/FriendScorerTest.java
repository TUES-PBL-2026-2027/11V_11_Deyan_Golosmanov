package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.Rating;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class FriendScorerTest {

    private static final double TOLERANCE = 0.001;
    private static final MediaKey CANDIDATE_KEY = new MediaKey(999, MediaType.MOVIE);
    private static final Candidate CANDIDATE = new Candidate(CANDIDATE_KEY, "Arrival", Set.of(), null);

    private final FriendScorer scorer = new FriendScorer();

    @Test
    void averageDifferenceOfOneGivesExpectedSimilarityAndTrustForTenSharedTitles() {
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 10, 8);
        Map<MediaKey, Rating> ivanRatings = new HashMap<>(ratedMovies(1, 10, 9));
        ivanRatings.put(CANDIDATE_KEY, new Rating(9));

        FriendScorer.TasteMatch match = scorer.measureTasteMatch(myRatings, ivanRatings);
        assertThat(match.sharedTitles()).isEqualTo(10);
        assertThat(match.similarity()).isCloseTo(0.889, within(TOLERANCE));
        assertThat(match.trust()).isCloseTo(0.593, within(TOLERANCE));

        RecommendationContext context = contextWith(myRatings, List.of(new FriendRatings("Ivan", ivanRatings)));
        Optional<Signal> result = scorer.score(CANDIDATE, context);

        assertThat(result).isPresent();
        Signal signal = result.get();
        double expectedTrust = (8.0 / 9.0) * (10.0 / 15.0);
        assertThat(signal.score()).isCloseTo((9.0 - 1.0) / 9.0, within(TOLERANCE));
        assertThat(signal.weight()).isCloseTo(0.6 * expectedTrust / (expectedTrust + 1.0), within(TOLERANCE));
        assertThat(signal.reasons()).containsExactly("Ivan (89% taste match) rated it 9/10");
    }

    @Test
    void reasonOmitsTasteMatchPercentageWithFewerThanThreeSharedTitles() {
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 2, 8);
        Map<MediaKey, Rating> ivanRatings = new HashMap<>(ratedMovies(1, 2, 9));
        ivanRatings.put(CANDIDATE_KEY, new Rating(9));

        RecommendationContext context = contextWith(myRatings, List.of(new FriendRatings("Ivan", ivanRatings)));
        Signal signal = scorer.score(CANDIDATE, context).orElseThrow();

        assertThat(signal.reasons()).containsExactly("Ivan rated it 9/10");
    }

    @Test
    void reasonIncludesTasteMatchPercentageAtThreeSharedTitles() {
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 3, 8);
        Map<MediaKey, Rating> ivanRatings = new HashMap<>(ratedMovies(1, 3, 9));
        ivanRatings.put(CANDIDATE_KEY, new Rating(9));

        RecommendationContext context = contextWith(myRatings, List.of(new FriendRatings("Ivan", ivanRatings)));
        Signal signal = scorer.score(CANDIDATE, context).orElseThrow();

        assertThat(signal.reasons()).containsExactly("Ivan (89% taste match) rated it 9/10");
    }

    @Test
    void zeroSharedTitlesProducesNoSignal() {
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 5, 8);
        Map<MediaKey, Rating> friendRatings = new HashMap<>(ratedMovies(100, 5, 8));
        friendRatings.put(CANDIDATE_KEY, new Rating(9));

        RecommendationContext context = contextWith(myRatings, List.of(new FriendRatings("Ivan", friendRatings)));

        assertThat(scorer.score(CANDIDATE, context)).isEmpty();
    }

    @Test
    void oppositeTasteFriendHasZeroTrustAndProducesNoSignal() {
        Map<MediaKey, Rating> myRatings = new HashMap<>();
        Map<MediaKey, Rating> oppositeRatings = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            MediaKey key = new MediaKey(i, MediaType.MOVIE);
            myRatings.put(key, new Rating(i % 2 == 0 ? 1 : 10));
            oppositeRatings.put(key, new Rating(i % 2 == 0 ? 10 : 1));
        }
        oppositeRatings.put(CANDIDATE_KEY, new Rating(10));

        FriendScorer.TasteMatch match = scorer.measureTasteMatch(myRatings, oppositeRatings);
        assertThat(match.similarity()).isCloseTo(0.0, within(TOLERANCE));
        assertThat(match.trust()).isCloseTo(0.0, within(TOLERANCE));

        RecommendationContext context = contextWith(myRatings, List.of(new FriendRatings("Petar", oppositeRatings)));
        assertThat(scorer.score(CANDIDATE, context)).isEmpty();
    }

    @Test
    void friendWhoDidNotRateCandidateProducesNoSignal() {
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 10, 8);
        Map<MediaKey, Rating> ivanRatings = ratedMovies(1, 10, 8);

        RecommendationContext context = contextWith(myRatings, List.of(new FriendRatings("Ivan", ivanRatings)));
        assertThat(scorer.score(CANDIDATE, context)).isEmpty();
    }

    @Test
    void newUserWithNoRatingsProducesNoSignal() {
        Map<MediaKey, Rating> ivanRatings = Map.of(CANDIDATE_KEY, new Rating(9));
        RecommendationContext context = contextWith(Map.of(), List.of(new FriendRatings("Ivan", ivanRatings)));

        assertThat(scorer.score(CANDIDATE, context)).isEmpty();
    }

    @Test
    void severalFriendsCombineByTrustWeightAndOrderReasonsByTrustDescending() {
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 10, 10);

        Map<MediaKey, Rating> milaRatings = new HashMap<>(ratedMovies(1, 2, 10));
        milaRatings.put(CANDIDATE_KEY, new Rating(5));

        Map<MediaKey, Rating> ivanRatings = new HashMap<>(ratedMovies(1, 10, 9));
        ivanRatings.put(CANDIDATE_KEY, new Rating(9));

        Map<MediaKey, Rating> oppositeRatings = new HashMap<>(ratedMovies(1, 5, 1));
        oppositeRatings.put(CANDIDATE_KEY, new Rating(1));

        Map<MediaKey, Rating> zeroSharedRatings = Map.of(CANDIDATE_KEY, new Rating(10));
        Map<MediaKey, Rating> didNotRateCandidate = ratedMovies(1, 10, 10);

        RecommendationContext context = contextWith(myRatings, List.of(
                new FriendRatings("Mila", milaRatings),
                new FriendRatings("Petar", oppositeRatings),
                new FriendRatings("Elena", zeroSharedRatings),
                new FriendRatings("Georgi", didNotRateCandidate),
                new FriendRatings("Ivan", ivanRatings)));

        Signal signal = scorer.score(CANDIDATE, context).orElseThrow();

        double ivanTrust = (8.0 / 9.0) * (10.0 / 15.0);
        double milaTrust = 1.0 * (2.0 / 7.0);
        double totalTrust = ivanTrust + milaTrust;
        double weightedRating = (ivanTrust * 9.0 + milaTrust * 5.0) / totalTrust;

        assertThat(signal.score()).isCloseTo((weightedRating - 1.0) / 9.0, within(TOLERANCE));
        assertThat(signal.weight()).isCloseTo(0.6 * totalTrust / (totalTrust + 1.0), within(TOLERANCE));
        assertThat(signal.reasons()).containsExactly(
                "Ivan (89% taste match) rated it 9/10",
                "Mila rated it 5/10");
    }

    @Test
    void equalTrustFriendsOrderReasonsDeterministicallyByUsername() {
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 4, 8);
        Map<MediaKey, Rating> zoraRatings = new HashMap<>(ratedMovies(1, 4, 8));
        zoraRatings.put(CANDIDATE_KEY, new Rating(9));
        Map<MediaKey, Rating> anaRatings = new HashMap<>(ratedMovies(1, 4, 8));
        anaRatings.put(CANDIDATE_KEY, new Rating(7));

        RecommendationContext context = contextWith(myRatings, List.of(
                new FriendRatings("Zora", zoraRatings),
                new FriendRatings("Ana", anaRatings)));

        Signal signal = scorer.score(CANDIDATE, context).orElseThrow();

        assertThat(signal.reasons()).containsExactly(
                "Ana (100% taste match) rated it 7/10",
                "Zora (100% taste match) rated it 9/10");
    }

    @Test
    void rejectsNullArguments() {
        RecommendationContext context = contextWith(Map.of(), List.of());
        assertThatThrownBy(() -> scorer.score(null, context)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> scorer.score(CANDIDATE, null)).isInstanceOf(NullPointerException.class);
    }

    private static Map<MediaKey, Rating> ratedMovies(int startId, int count, int ratingValue) {
        Map<MediaKey, Rating> ratings = new HashMap<>();
        for (int i = 0; i < count; i++) {
            ratings.put(new MediaKey(startId + i, MediaType.MOVIE), new Rating(ratingValue));
        }
        return ratings;
    }

    private static RecommendationContext contextWith(Map<MediaKey, Rating> userRatings, List<FriendRatings> friends) {
        return new RecommendationContext(userRatings, userRatings.keySet(), friends, Map.of(), 6.5);
    }
}
