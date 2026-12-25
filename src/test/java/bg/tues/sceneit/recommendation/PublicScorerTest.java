package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.PublicRating;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class PublicScorerTest {

    private static final double TOLERANCE = 0.001;
    private static final MediaKey MOVIE_KEY = new MediaKey(10, MediaType.MOVIE);

    private final PublicScorer scorer = new PublicScorer();

    @Test
    void bayesianRatingMatchesTaskTableExample() {
        PublicRating publicRating = new PublicRating(8.0, 500);
        Candidate candidate = new Candidate(MOVIE_KEY, "Dune", Set.of(), publicRating);
        RecommendationContext context = contextWithAverage(6.5);

        assertThat(scorer.bayesianRating(publicRating, 6.5)).isCloseTo(7.25, within(TOLERANCE));

        Signal signal = scorer.score(candidate, context).orElseThrow();
        assertThat(signal.score()).isCloseTo(0.725, within(TOLERANCE));
        assertThat(signal.weight()).isCloseTo(0.3, within(TOLERANCE));
        assertThat(signal.reasons()).containsExactly("8.0 on TMDB");
    }

    @Test
    void reasonUsesDotDecimalSeparatorRegardlessOfDefaultLocale() {
        Locale previous = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        try {
            Candidate candidate = new Candidate(MOVIE_KEY, "Interstellar", Set.of(), new PublicRating(8.4, 2500));
            Signal signal = scorer.score(candidate, contextWithAverage(6.5)).orElseThrow();

            assertThat(signal.reasons()).containsExactly("8.4 on TMDB");
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void zeroVotesProducesNoSignal() {
        Candidate candidate = new Candidate(MOVIE_KEY, "Unreleased", Set.of(), new PublicRating(9.0, 0));

        assertThat(scorer.score(candidate, contextWithAverage(6.5))).isEmpty();
    }

    @Test
    void nullPublicRatingProducesNoSignal() {
        Candidate candidate = new Candidate(MOVIE_KEY, "Unknown Rating", Set.of(), null);

        assertThat(scorer.score(candidate, contextWithAverage(6.5))).isEmpty();
    }

    @Test
    void fewVotesPullScoreTowardCatalogAverageWhileManyVotesTrustTmdbAverage() {
        RecommendationContext context = contextWithAverage(6.5);
        Candidate fewVotes = new Candidate(MOVIE_KEY, "Indie Gem", Set.of(), new PublicRating(9.0, 10));
        Candidate manyVotes = new Candidate(new MediaKey(11, MediaType.MOVIE), "Classic", Set.of(), new PublicRating(9.0, 5000));

        double fewVotesScore = scorer.score(fewVotes, context).orElseThrow().score();
        double manyVotesScore = scorer.score(manyVotes, context).orElseThrow().score();

        assertThat(fewVotesScore).isLessThan(0.70);
        assertThat(manyVotesScore).isGreaterThan(0.87);
    }

    @Test
    void rejectsNullArguments() {
        Candidate candidate = new Candidate(MOVIE_KEY, "Dune", Set.of(), new PublicRating(8.0, 500));
        RecommendationContext context = contextWithAverage(6.5);

        assertThatThrownBy(() -> scorer.score(null, context)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> scorer.score(candidate, null)).isInstanceOf(NullPointerException.class);
    }

    private static RecommendationContext contextWithAverage(double averagePublicRating) {
        return new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of(), averagePublicRating);
    }
}
