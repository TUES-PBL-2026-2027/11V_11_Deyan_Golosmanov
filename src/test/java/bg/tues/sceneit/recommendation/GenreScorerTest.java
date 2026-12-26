package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.Rating;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GenreScorerTest {

    private static final double TOLERANCE = 0.001;
    private static final Genre SCI_FI = new Genre(878, "Science Fiction");
    private static final Genre DRAMA = new Genre(18, "Drama");
    private static final Genre COMEDY = new Genre(35, "Comedy");
    private static final Genre THRILLER = new Genre(53, "Thriller");
    private static final Genre HORROR = new Genre(27, "Horror");
    private static final MediaKey CANDIDATE_KEY = new MediaKey(500, MediaType.MOVIE);

    private final GenreScorer scorer = new GenreScorer();

    @Test
    void genreScoreMatchesTaskTableExample() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 9, SCI_FI),
                group(4, 3, 5, DRAMA));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Ex Machina", Set.of(SCI_FI), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        assertThat(signal.score()).isCloseTo(0.667, within(TOLERANCE));
        assertThat(signal.weight()).isCloseTo(0.2, within(TOLERANCE));
        assertThat(signal.reasons()).containsExactly("you rate Science Fiction highly");
    }

    @Test
    void candidateWithNoGenresProducesNoSignal() {
        RecommendationContext context = contextWithRatedGenres(group(1, 3, 9, SCI_FI));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Mystery Film", Set.of(), null);

        assertThat(scorer.score(candidate, context)).isEmpty();
    }

    @Test
    void newUserWithNoRatingsProducesNoSignal() {
        RecommendationContext context = new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of());
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Ex Machina", Set.of(SCI_FI), null);

        assertThat(scorer.score(candidate, context)).isEmpty();
    }

    @Test
    void candidateWithOnlyUnratedGenresIsNeutralWithoutGivingReason() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 9, SCI_FI),
                group(4, 3, 5, DRAMA));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Superbad", Set.of(COMEDY), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        assertThat(signal.score()).isCloseTo(0.5, within(TOLERANCE));
        assertThat(signal.weight()).isCloseTo(0.2, within(TOLERANCE));
        assertThat(signal.reasons()).isEmpty();
    }

    @Test
    void onlyGenresTheUserHasRatedCountTowardTheScore() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 9, SCI_FI),
                group(4, 3, 5, DRAMA));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Galaxy Quest", Set.of(SCI_FI, COMEDY), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        assertThat(signal.score()).isCloseTo(0.667, within(TOLERANCE));
        assertThat(signal.reasons()).containsExactly("you rate Science Fiction highly");
    }

    @Test
    void genreRatedBelowAverageLowersScoreWithoutGivingReason() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 9, SCI_FI),
                group(4, 3, 5, DRAMA));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Slow Drama", Set.of(DRAMA), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        assertThat(signal.score()).isCloseTo(0.333, within(TOLERANCE));
        assertThat(signal.reasons()).isEmpty();
    }

    @Test
    void genreRatedEqualToOverallAverageIsNeutralWithoutGivingReason() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 7, SCI_FI),
                group(4, 3, 7, DRAMA));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Balanced Sci-Fi", Set.of(SCI_FI), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        assertThat(signal.score()).isCloseTo(0.5, within(TOLERANCE));
        assertThat(signal.reasons()).isEmpty();
    }

    @Test
    void slightPreferenceIsNotGivenAsReason() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 8, SCI_FI),
                group(4, 3, 7, DRAMA));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Ex Machina", Set.of(SCI_FI), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        // Overall avg is 7.5, so the Sci-Fi offset is only 0.5 * 3/6 = 0.25.
        assertThat(signal.score()).isGreaterThan(0.5);
        assertThat(signal.reasons()).isEmpty();
    }

    @Test
    void multipleRatedGenresAverageTheirOffsetsAndOrderPositiveReasonsByAffinity() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 10, SCI_FI),
                group(4, 3, 8, THRILLER),
                group(7, 3, 3, DRAMA));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Inception", Set.of(THRILLER, SCI_FI), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        // Overall avg is 7. Sci-Fi offset = 3 * 3/6 = 1.5; Thriller offset = 1 * 3/6 = 0.5; avg = 1.0.
        assertThat(signal.score()).isCloseTo(0.667, within(TOLERANCE));
        assertThat(signal.reasons()).containsExactly("you rate Science Fiction and Thriller highly");
    }

    @Test
    void namesAllLikedGenresInOneReason() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 3, 10, SCI_FI),
                group(4, 3, 9, THRILLER),
                group(7, 3, 8, DRAMA),
                group(10, 6, 1, COMEDY));
        Candidate candidate = new Candidate(CANDIDATE_KEY, "Inception", Set.of(DRAMA, THRILLER, SCI_FI), null);

        Signal signal = scorer.score(candidate, context).orElseThrow();

        assertThat(signal.reasons()).containsExactly("you rate Science Fiction, Thriller and Drama highly");
    }

    @Test
    void extremeOffsetsAreClampedInsideZeroToOne() {
        RecommendationContext context = contextWithRatedGenres(
                group(1, 10, 10, SCI_FI),
                group(20, 10, 1, HORROR));

        Signal loved = scorer.score(new Candidate(CANDIDATE_KEY, "Loved", Set.of(SCI_FI), null), context)
                .orElseThrow();
        Signal disliked = scorer.score(new Candidate(new MediaKey(501, MediaType.MOVIE), "Disliked", Set.of(HORROR), null), context)
                .orElseThrow();

        assertThat(loved.score()).isEqualTo(1.0);
        assertThat(loved.reasons()).containsExactly("you rate Science Fiction highly");
        assertThat(disliked.score()).isEqualTo(0.0);
        assertThat(disliked.reasons()).isEmpty();
    }

    private record RatedGroup(int startId, int count, int rating, Genre genre) {
    }

    private static RatedGroup group(int startId, int count, int rating, Genre genre) {
        return new RatedGroup(startId, count, rating, genre);
    }

    private static RecommendationContext contextWithRatedGenres(RatedGroup... groups) {
        Map<MediaKey, Rating> ratings = new HashMap<>();
        Map<MediaKey, Set<Genre>> genresByMedia = new HashMap<>();
        for (RatedGroup group : groups) {
            for (int i = 0; i < group.count(); i++) {
                MediaKey key = new MediaKey(group.startId() + i, MediaType.MOVIE);
                ratings.put(key, new Rating(group.rating()));
                genresByMedia.put(key, Set.of(group.genre()));
            }
        }
        return new RecommendationContext(ratings, ratings.keySet(), List.of(), genresByMedia);
    }
}
