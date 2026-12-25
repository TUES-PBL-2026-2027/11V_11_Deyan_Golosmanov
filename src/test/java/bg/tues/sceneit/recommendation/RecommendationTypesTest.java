package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Rating;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecommendationTypesTest {

    private static final MediaKey MOVIE_KEY = new MediaKey(603, MediaType.MOVIE);
    private static final Genre SCI_FI = new Genre(878, "Science Fiction");

    @Test
    void candidateMakesDefensiveCopyOfGenresAndAllowsNullPublicRating() {
        Set<Genre> mutableGenres = new HashSet<>(Set.of(SCI_FI));
        Candidate candidate = new Candidate(MOVIE_KEY, "The Matrix", mutableGenres, null);
        mutableGenres.clear();

        assertThat(candidate.genres()).containsExactly(SCI_FI);
        assertThat(candidate.publicRating()).isNull();
        assertThatThrownBy(() -> candidate.genres().add(new Genre(28, "Action")))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void candidateRejectsNullOrBlankRequiredFields() {
        PublicRating rating = new PublicRating(8.7, 1000);
        assertThatThrownBy(() -> new Candidate(null, "The Matrix", Set.of(), rating))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Candidate(MOVIE_KEY, null, Set.of(), rating))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Candidate(MOVIE_KEY, "   ", Set.of(), rating))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Candidate(MOVIE_KEY, "The Matrix", null, rating))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void friendRatingsMakesDefensiveCopyAndRejectsInvalidInput() {
        Map<MediaKey, Rating> mutableRatings = new HashMap<>();
        mutableRatings.put(MOVIE_KEY, new Rating(9));
        FriendRatings friend = new FriendRatings("Ivan", mutableRatings);
        mutableRatings.clear();

        assertThat(friend.ratings()).containsEntry(MOVIE_KEY, new Rating(9));
        assertThatThrownBy(() -> friend.ratings().put(new MediaKey(1, MediaType.MOVIE), new Rating(5)))
                .isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(() -> new FriendRatings(null, Map.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new FriendRatings(" ", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FriendRatings("Ivan", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void contextMakesDeepDefensiveCopies() {
        Map<MediaKey, Rating> myRatings = new HashMap<>(Map.of(MOVIE_KEY, new Rating(8)));
        Set<MediaKey> logged = new HashSet<>(Set.of(MOVIE_KEY));
        List<FriendRatings> friends = new ArrayList<>(List.of(new FriendRatings("Ivan", Map.of())));
        Set<Genre> titleGenres = new HashSet<>(Set.of(SCI_FI));
        Map<MediaKey, Set<Genre>> genresByMedia = new HashMap<>();
        genresByMedia.put(MOVIE_KEY, titleGenres);

        RecommendationContext context = new RecommendationContext(myRatings, logged, friends, genresByMedia, 6.5);

        myRatings.clear();
        logged.clear();
        friends.clear();
        titleGenres.clear();
        genresByMedia.clear();

        assertThat(context.userRatings()).containsEntry(MOVIE_KEY, new Rating(8));
        assertThat(context.loggedMedia()).containsExactly(MOVIE_KEY);
        assertThat(context.friends()).hasSize(1);
        assertThat(context.genresByMedia().get(MOVIE_KEY)).containsExactly(SCI_FI);
        assertThat(context.hasLogged(MOVIE_KEY)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 10.1, Double.NaN, Double.POSITIVE_INFINITY})
    void contextRejectsOutOfRangeAveragePublicRating(double averagePublicRating) {
        assertThatThrownBy(() -> new RecommendationContext(
                Map.of(), Set.of(), List.of(), Map.of(), averagePublicRating))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void contextRejectsNullCollectionsAndNullGenreSets() {
        assertThatThrownBy(() -> new RecommendationContext(null, Set.of(), List.of(), Map.of(), 6.5))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new RecommendationContext(Map.of(), null, List.of(), Map.of(), 6.5))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new RecommendationContext(Map.of(), Set.of(), null, Map.of(), 6.5))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new RecommendationContext(Map.of(), Set.of(), List.of(), null, 6.5))
                .isInstanceOf(NullPointerException.class);

        Map<MediaKey, Set<Genre>> genresWithNullValue = new HashMap<>();
        genresWithNullValue.put(MOVIE_KEY, null);
        assertThatThrownBy(() -> new RecommendationContext(Map.of(), Set.of(), List.of(), genresWithNullValue, 6.5))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, 1.01, Double.NaN, Double.POSITIVE_INFINITY})
    void signalRejectsScoreOutsideZeroToOne(double score) {
        assertThatThrownBy(() -> new Signal(score, 0.5, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.5, Double.NaN, Double.POSITIVE_INFINITY})
    void signalRejectsNonPositiveWeight(double weight) {
        assertThatThrownBy(() -> new Signal(0.5, weight, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void signalAndRecommendationCopyReasonsDefensively() {
        List<String> mutableReasons = new ArrayList<>(List.of("8.4 on TMDB"));
        Signal signal = new Signal(0.8, 0.3, mutableReasons);
        Recommendation recommendation = new Recommendation(MOVIE_KEY, "The Matrix", 0.8, mutableReasons);
        mutableReasons.clear();

        assertThat(signal.reasons()).containsExactly("8.4 on TMDB");
        assertThat(recommendation.reasons()).containsExactly("8.4 on TMDB");
        assertThatThrownBy(() -> signal.reasons().add("extra"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> recommendation.reasons().add("extra"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
