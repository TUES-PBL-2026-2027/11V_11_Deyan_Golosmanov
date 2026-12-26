package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Rating;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.Order;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class RecommendationEngineTest {

    private static final double TOLERANCE = 0.001;
    private static final Genre SCI_FI = new Genre(878, "Science Fiction");
    private static final Genre DRAMA = new Genre(18, "Drama");

    private final FriendScorer friendScorer = new FriendScorer();
    private final PublicScorer publicScorer = new PublicScorer();
    private final GenreScorer genreScorer = new GenreScorer();
    private final RecommendationEngine engine = new RecommendationEngine(
            List.of(friendScorer, publicScorer, genreScorer));

    @Test
    void finalScoreMatchesTaskTableExample() {
        MediaKey candidateKey = new MediaKey(999, MediaType.MOVIE);
        Map<MediaKey, Rating> myRatings = ratedMovies(1, 10, 8);
        Map<MediaKey, Rating> ivanRatings = new HashMap<>(ratedMovies(1, 10, 9));
        ivanRatings.put(candidateKey, new Rating(9));

        Candidate candidate = new Candidate(candidateKey, "Arrival", Set.of(), new PublicRating(8.0, 500));
        RecommendationContext context = new RecommendationContext(
                myRatings, myRatings.keySet(), List.of(new FriendRatings("Ivan", ivanRatings)), Map.of());

        List<Recommendation> results = engine.recommend(List.of(candidate), context);

        assertThat(results).hasSize(1);
        Recommendation recommendation = results.getFirst();
        assertThat(recommendation.key()).isEqualTo(candidateKey);
        assertThat(recommendation.title()).isEqualTo("Arrival");
        assertThat(recommendation.score()).isCloseTo(0.795, within(TOLERANCE));
        assertThat(recommendation.reasons()).containsExactly(
                "Ivan (89% taste match) rated it 9/10",
                "8.0 on TMDB");
    }

    @Test
    void combinesAllThreeSignalsAndKeepsReasonsInScorerOrder() {
        MediaKey candidateKey = new MediaKey(999, MediaType.MOVIE);
        Map<MediaKey, Rating> myRatings = new HashMap<>();
        Map<MediaKey, Set<Genre>> genresByMedia = new HashMap<>();
        for (int i = 1; i <= 3; i++) {
            MediaKey key = new MediaKey(i, MediaType.MOVIE);
            myRatings.put(key, new Rating(9));
            genresByMedia.put(key, Set.of(SCI_FI));
        }
        for (int i = 4; i <= 6; i++) {
            MediaKey key = new MediaKey(i, MediaType.MOVIE);
            myRatings.put(key, new Rating(5));
            genresByMedia.put(key, Set.of(DRAMA));
        }
        Map<MediaKey, Rating> ivanRatings = new HashMap<>(myRatings);
        ivanRatings.put(candidateKey, new Rating(9));

        Candidate candidate = new Candidate(candidateKey, "Interstellar", Set.of(SCI_FI), new PublicRating(8.4, 500));
        RecommendationContext context = new RecommendationContext(
                myRatings, myRatings.keySet(), List.of(new FriendRatings("Ivan", ivanRatings)), genresByMedia);

        Recommendation recommendation = engine.recommend(List.of(candidate), context).getFirst();

        Signal friendSignal = friendScorer.score(candidate, context).orElseThrow();
        Signal publicSignal = publicScorer.score(candidate, context).orElseThrow();
        Signal genreSignal = genreScorer.score(candidate, context).orElseThrow();
        double expected = (friendSignal.weight() * friendSignal.score()
                + publicSignal.weight() * publicSignal.score()
                + genreSignal.weight() * genreSignal.score())
                / (friendSignal.weight() + publicSignal.weight() + genreSignal.weight());

        assertThat(recommendation.score()).isCloseTo(expected, within(TOLERANCE));
        assertThat(recommendation.reasons()).containsExactly(
                "Ivan (100% taste match) rated it 9/10",
                "8.4 on TMDB",
                "you rate Science Fiction highly");
    }

    @Test
    void lovedGenreRanksAboveUnknownGenreWithTheSamePublicRating() {
        MediaKey lovedTitle = new MediaKey(1, MediaType.MOVIE);
        MediaKey otherTitle = new MediaKey(2, MediaType.MOVIE);
        PublicRating samePublicRating = new PublicRating(8.5, 20_000);
        Candidate lovedGenre = new Candidate(
                new MediaKey(3, MediaType.MOVIE), "Interstellar", Set.of(SCI_FI), samePublicRating);
        Candidate unknownGenre = new Candidate(
                new MediaKey(4, MediaType.MOVIE), "Airplane!", Set.of(new Genre(35, "Comedy")), samePublicRating);
        Map<MediaKey, Rating> myRatings = Map.of(lovedTitle, new Rating(10), otherTitle, new Rating(6));
        RecommendationContext context = new RecommendationContext(
                myRatings, myRatings.keySet(), List.of(), Map.of(lovedTitle, Set.of(SCI_FI), otherTitle, Set.of()));

        List<Recommendation> results = engine.recommend(List.of(unknownGenre, lovedGenre), context);

        assertThat(results).extracting(Recommendation::title).containsExactly("Interstellar", "Airplane!");
    }

    @Test
    void newUserWithNoRatingsGetsPublicScoreOnly() {
        MediaKey candidateKey = new MediaKey(55, MediaType.MOVIE);
        Candidate candidate = new Candidate(candidateKey, "Dune", Set.of(SCI_FI), new PublicRating(8.0, 500));
        FriendRatings friend = new FriendRatings("Ivan", Map.of(candidateKey, new Rating(10)));
        RecommendationContext context = new RecommendationContext(
                Map.of(), Set.of(), List.of(friend), Map.of());

        List<Recommendation> results = engine.recommend(List.of(candidate), context);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().score()).isCloseTo(0.725, within(TOLERANCE));
        assertThat(results.getFirst().reasons()).containsExactly("8.0 on TMDB");
    }

    @Test
    void alreadyLoggedTitlesWatchedAndWatchlistAreNeverRecommended() {
        MediaKey watchedRated = new MediaKey(1, MediaType.MOVIE);
        MediaKey watchedUnrated = new MediaKey(2, MediaType.MOVIE);
        MediaKey watchlist = new MediaKey(3, MediaType.SHOW);
        MediaKey unlogged = new MediaKey(4, MediaType.MOVIE);

        PublicRating rating = new PublicRating(8.5, 1000);
        List<Candidate> candidates = List.of(
                new Candidate(watchedRated, "Watched Rated", Set.of(), rating),
                new Candidate(watchedUnrated, "Watched Unrated", Set.of(), rating),
                new Candidate(watchlist, "On Watchlist", Set.of(), rating),
                new Candidate(unlogged, "Fresh Pick", Set.of(), rating));

        RecommendationContext context = new RecommendationContext(
                Map.of(watchedRated, new Rating(9)),
                Set.of(watchedRated, watchedUnrated, watchlist),
                List.of(),
                Map.of());

        List<Recommendation> results = engine.recommend(candidates, context);

        assertThat(results).extracting(Recommendation::key).containsExactly(unlogged);
    }

    @Test
    void emptyCandidatesProducesEmptyResults() {
        RecommendationContext context = new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of());

        assertThat(engine.recommend(List.of(), context)).isEmpty();
    }

    @Test
    void candidateWithNoSignalsIsExcluded() {
        Candidate noData = new Candidate(new MediaKey(1, MediaType.MOVIE), "No Data", Set.of(), null);
        Candidate zeroVotes = new Candidate(new MediaKey(2, MediaType.MOVIE), "No Votes", Set.of(SCI_FI), new PublicRating(9.0, 0));
        Candidate valid = new Candidate(new MediaKey(3, MediaType.MOVIE), "Valid", Set.of(), new PublicRating(7.5, 300));
        RecommendationContext context = new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of());

        List<Recommendation> results = engine.recommend(List.of(noData, zeroVotes, valid), context);

        assertThat(results).extracting(Recommendation::key).containsExactly(valid.key());
    }

    @Test
    void duplicateCandidatesWithSameKeyAppearOnce() {
        MediaKey key = new MediaKey(42, MediaType.MOVIE);
        Candidate first = new Candidate(key, "Arrival", Set.of(), new PublicRating(8.0, 500));
        Candidate duplicate = new Candidate(key, "Arrival", Set.of(), new PublicRating(8.0, 500));
        RecommendationContext context = new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of());

        List<Recommendation> results = engine.recommend(List.of(first, duplicate), context);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().key()).isEqualTo(key);
    }

    @Test
    void ranksByScoreDescendingAndBreaksEqualScoresDeterministically() {
        PublicRating high = new PublicRating(9.0, 1000);
        PublicRating equal = new PublicRating(8.0, 500);

        Candidate highest = new Candidate(new MediaKey(99, MediaType.MOVIE), "Zebra", Set.of(), high);
        Candidate alpha = new Candidate(new MediaKey(50, MediaType.MOVIE), "Alpha", Set.of(), equal);
        Candidate duneMovieLowId = new Candidate(new MediaKey(10, MediaType.MOVIE), "Dune", Set.of(), equal);
        Candidate duneMovieHighId = new Candidate(new MediaKey(20, MediaType.MOVIE), "Dune", Set.of(), equal);
        Candidate duneShow = new Candidate(new MediaKey(5, MediaType.SHOW), "Dune", Set.of(), equal);

        RecommendationContext context = new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of());

        List<Candidate> forward = List.of(duneShow, duneMovieHighId, alpha, highest, duneMovieLowId);
        List<Candidate> reversed = forward.reversed();

        List<Recommendation> forwardResults = engine.recommend(forward, context);
        List<Recommendation> reversedResults = engine.recommend(reversed, context);

        assertThat(forwardResults).extracting(Recommendation::key).containsExactly(
                highest.key(),
                alpha.key(),
                duneMovieLowId.key(),
                duneMovieHighId.key(),
                duneShow.key());
        assertThat(reversedResults).isEqualTo(forwardResults);
    }

    @Test
    void engineDependsOnlyOnScorerInterface() {
        Scorer strongFake = (candidate, context) -> Optional.of(new Signal(0.9, 3.0, List.of("strong reason")));
        Scorer weakFake = (candidate, context) -> Optional.of(new Signal(0.3, 1.0, List.of("weak reason")));
        Scorer silentFake = (candidate, context) -> Optional.empty();

        RecommendationEngine customEngine = new RecommendationEngine(List.of(strongFake, silentFake, weakFake));
        Candidate candidate = new Candidate(new MediaKey(7, MediaType.MOVIE), "Test Movie", Set.of(), null);
        RecommendationContext context = new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of());

        List<Recommendation> results = customEngine.recommend(List.of(candidate), context);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().score()).isCloseTo(0.75, within(TOLERANCE));
        assertThat(results.getFirst().reasons()).containsExactly("strong reason", "weak reason");
    }

    @Test
    void scorersDeclareFixedOrderFriendThenPublicThenGenre() {
        int friendOrder = FriendScorer.class.getAnnotation(Order.class).value();
        int publicOrder = PublicScorer.class.getAnnotation(Order.class).value();
        int genreOrder = GenreScorer.class.getAnnotation(Order.class).value();

        assertThat(friendOrder).isLessThan(publicOrder);
        assertThat(publicOrder).isLessThan(genreOrder);
    }

    @Test
    void rejectsNullInputs() {
        RecommendationContext context = new RecommendationContext(Map.of(), Set.of(), List.of(), Map.of());
        List<Candidate> candidatesWithNull = new ArrayList<>();
        candidatesWithNull.add(null);

        assertThatThrownBy(() -> new RecommendationEngine(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> engine.recommend(null, context)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> engine.recommend(List.of(), null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> engine.recommend(candidatesWithNull, context)).isInstanceOf(NullPointerException.class);
    }

    private static Map<MediaKey, Rating> ratedMovies(int startId, int count, int ratingValue) {
        Map<MediaKey, Rating> ratings = new HashMap<>();
        for (int i = 0; i < count; i++) {
            ratings.put(new MediaKey(startId + i, MediaType.MOVIE), new Rating(ratingValue));
        }
        return ratings;
    }
}
