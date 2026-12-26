package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.recommendation.FriendScorer;
import bg.tues.sceneit.recommendation.GenreScorer;
import bg.tues.sceneit.recommendation.PublicScorer;
import bg.tues.sceneit.recommendation.RecommendationEngine;
import bg.tues.sceneit.support.FakeMediaCatalog;
import bg.tues.sceneit.support.SocialFixture;
import bg.tues.sceneit.support.TestMedia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class RecommendationServiceTest {

    private static final double TOLERANCE = 0.001;
    private static final PublicRating WELL_RATED = new PublicRating(8.0, 500);
    private static final Genre SCIENCE_FICTION = new Genre(878, "Science Fiction");
    private static final Genre DRAMA = new Genre(18, "Drama");
    private static final Media INCEPTION = TestMedia.movie(1, "Inception", SCIENCE_FICTION);
    private static final Media TITANIC = TestMedia.movie(2, "Titanic", DRAMA);
    private static final Media HEAT = TestMedia.movie(3, "Heat");
    private static final Media ARRIVAL = TestMedia.movie(4, "Arrival", WELL_RATED);
    private static final Media DUNE = TestMedia.movie(5, "Dune", WELL_RATED, SCIENCE_FICTION);

    private SocialFixture social;
    private FakeMediaCatalog catalog;
    private RecommendationService service;
    private UserProfile deyan;
    private UserProfile ivan;

    @BeforeEach
    void setUp() {
        social = new SocialFixture();
        catalog = new FakeMediaCatalog(List.of());
        service = new RecommendationService(
                social.friendshipService, social.logs, new CatalogSuggestions(catalog),
                new RecommendationEngine(List.of(new FriendScorer(), new PublicScorer(), new GenreScorer())));
        deyan = social.addUser("deyan");
        ivan = social.addUser("ivan");
    }

    @Test
    void titleRatedByFriendIsRecommendedWithReason() {
        shareThreeRatingsWithIvan();
        social.watched(ivan, ARRIVAL, 9);

        RecommendedTitle recommendation = service.recommendFor(deyan.id()).getFirst();

        assertThat(recommendation.media().key()).isEqualTo(ARRIVAL.key());
        assertThat(recommendation.reasons()).containsExactly("ivan (100% taste match) rated it 9/10", "8.0 on TMDB");
    }

    @Test
    void titleSuggestedByFriendAndCatalogAppearsOnce() {
        shareThreeRatingsWithIvan();
        social.watched(ivan, ARRIVAL, 9);
        catalog.setSimilar(INCEPTION.key(), ARRIVAL);

        assertThat(service.recommendFor(deyan.id()))
                .extracting(title -> title.media().key())
                .containsExactly(ARRIVAL.key());
    }

    @Test
    void ratingsOfPeopleWhoAreNotFriendsAreIgnored() {
        social.askWithoutAnswer(ivan, deyan);
        social.watched(deyan, INCEPTION, 9);
        social.watched(ivan, INCEPTION, 9);
        social.watched(ivan, ARRIVAL, 9);

        assertThat(service.recommendFor(deyan.id())).isEmpty();
    }

    @Test
    void catalogIsAskedAboutTheThreeBestRatedTitles() {
        social.watched(deyan, INCEPTION, 10);
        social.watched(deyan, TITANIC, 3);
        social.watched(deyan, HEAT, 8);
        social.watched(deyan, ARRIVAL, 9);
        catalog.setSimilar(INCEPTION.key(), DUNE);

        List<RecommendedTitle> recommendations = service.recommendFor(deyan.id());

        assertThat(catalog.requestedKeys()).containsExactly(INCEPTION.key(), ARRIVAL.key(), HEAT.key());
        assertThat(recommendations).extracting(title -> title.media().key()).containsExactly(DUNE.key());
        assertThat(recommendations.getFirst().reasons())
                .containsExactly("8.0 on TMDB", "you rate Science Fiction highly");
    }

    @Test
    void dislikedTitlesAreNotUsedToFindSimilarOnes() {
        social.watched(deyan, INCEPTION, 5);
        social.watched(deyan, HEAT, 6);
        catalog.setSimilar(INCEPTION.key(), DUNE);
        catalog.setSimilar(HEAT.key(), ARRIVAL);

        assertThat(service.recommendFor(deyan.id())).extracting(title -> title.media().key()).containsExactly(ARRIVAL.key());
        assertThat(catalog.requestedKeys()).containsExactly(HEAT.key());
    }

    @Test
    void userWhoDislikedEverythingGetsPopularTitles() {
        social.watched(deyan, INCEPTION, 1);
        catalog.setSimilar(INCEPTION.key(), DUNE);
        catalog.setPopular(ARRIVAL);

        assertThat(service.recommendFor(deyan.id())).extracting(title -> title.media().key()).containsExactly(ARRIVAL.key());
    }

    @Test
    void newUserGetsPopularTitles() {
        catalog.setPopular(ARRIVAL);

        assertThat(service.recommendFor(deyan.id())).extracting(title -> title.media().key()).containsExactly(ARRIVAL.key());
    }

    @Test
    void popularTitlesAreUsedWhenCatalogKnowsNothingSimilar() {
        social.watched(deyan, INCEPTION, 9);
        catalog.setPopular(ARRIVAL);

        assertThat(service.recommendFor(deyan.id())).extracting(title -> title.media().key()).containsExactly(ARRIVAL.key());
    }

    @Test
    void wellRatedTitlesInOurDatabaseDoNotLiftLittleKnownOnes() {
        Media poorlyRated = TestMedia.movie(6, "Revenge", new PublicRating(5.2, 100));
        Media classic = TestMedia.movie(7, "The Godfather", new PublicRating(8.7, 20_000));
        social.watched(ivan, classic, 10);
        catalog.setPopular(poorlyRated, ARRIVAL);

        List<RecommendedTitle> recommendations = service.recommendFor(deyan.id());

        assertThat(recommendations).extracting(title -> title.media().key())
                .containsExactly(ARRIVAL.key(), poorlyRated.key());
        assertThat(recommendations.getFirst().score()).isCloseTo(0.725, within(TOLERANCE));
        assertThat(recommendations.getLast().score()).isLessThan(0.65);
    }

    @Test
    void loggedTitlesAreNeverRecommended() {
        social.watched(deyan, ARRIVAL, null);
        social.wantsToWatch(deyan, DUNE);
        catalog.setPopular(ARRIVAL, DUNE);

        assertThat(service.recommendFor(deyan.id())).isEmpty();
    }

    @Test
    void friendsTitlesAreStillRecommendedWhenCatalogIsDown() {
        shareThreeRatingsWithIvan();
        social.watched(ivan, ARRIVAL, 9);
        catalog.goDown();

        assertThat(service.recommendFor(deyan.id())).extracting(title -> title.media().key()).containsExactly(ARRIVAL.key());
    }

    @Test
    void newUserGetsEmptyListWhenCatalogIsDown() {
        catalog.goDown();

        assertThat(service.recommendFor(deyan.id())).isEmpty();
    }

    @Test
    void numberOfResultsIsLimited() {
        Media[] manyTitles = IntStream.rangeClosed(1, RecommendationService.MAX_RESULTS + 5)
                .mapToObj(tmdbId -> TestMedia.movie(tmdbId, "Movie " + tmdbId, WELL_RATED))
                .toArray(Media[]::new);
        catalog.setPopular(manyTitles);

        assertThat(service.recommendFor(deyan.id())).hasSize(RecommendationService.MAX_RESULTS);
    }

    private void shareThreeRatingsWithIvan() {
        social.befriend(ivan, deyan);
        for (Media title : List.of(INCEPTION, TITANIC, HEAT)) {
            social.watched(deyan, title, 8);
            social.watched(ivan, title, 8);
        }
    }
}
