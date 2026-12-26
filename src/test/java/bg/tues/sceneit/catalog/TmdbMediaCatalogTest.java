package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Show;
import bg.tues.sceneit.domain.TitleDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

/**
 * Runs the adapter against a fake TMDB server, so the tests need no internet or real API key.
 */
class TmdbMediaCatalogTest {

    private static final String BASE_URL = "https://tmdb.test/3";
    private static final String IMAGE_BASE_URL = "https://images.test/w342";
    private static final String BACKDROP_BASE_URL = "https://images.test/w1280";
    private static final String API_KEY = "test-key";
    private static final String MOVIE_GENRES = """
            {"genres": [{"id": 28, "name": "Action"}, {"id": 878, "name": "Science Fiction"}]}
            """;
    private static final String SHOW_GENRES = """
            {"genres": [{"id": 18, "name": "Drama"}]}
            """;
    private static final String SEARCH_RESULTS = """
            {"results": [
              {"id": 27205, "media_type": "movie", "title": "Inception", "release_date": "2010-07-15",
               "poster_path": "/inception.jpg", "genre_ids": [28, 878],
               "vote_average": 8.4, "vote_count": 41000},
              {"id": 1396, "media_type": "tv", "name": "Breaking Bad", "first_air_date": "2008-01-20",
               "poster_path": "/bb.jpg", "genre_ids": [18]},
              {"id": 6193, "media_type": "person", "name": "Leonardo DiCaprio"},
              {"id": 99, "media_type": "movie", "title": "Unreleased", "release_date": "", "poster_path": null}
            ]}
            """;

    private static final String INCEPTION_DETAILS = """
            {"id": 27205, "title": "Inception", "release_date": "2010-07-15", "poster_path": "/inception.jpg",
             "genres": [{"id": 28, "name": "Action"}], "vote_average": 8.4, "vote_count": 41000, "runtime": 148}
            """;
    private static final String BREAKING_BAD_DETAILS = """
            {"id": 1396, "name": "Breaking Bad", "first_air_date": "2008-01-20", "poster_path": "/bb.jpg",
             "genres": [{"id": 18, "name": "Drama"}], "vote_average": 9.0, "vote_count": 19000,
             "number_of_seasons": 5}
            """;
    private static final Genre ACTION = new Genre(28, "Action");
    private static final Genre SCIENCE_FICTION = new Genre(878, "Science Fiction");
    private static final Genre DRAMA = new Genre(18, "Drama");

    private MockRestServiceServer tmdb;
    private TmdbMediaCatalog catalog;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestInterceptor(new TmdbApiKeyInterceptor(API_KEY));
        tmdb = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();
        TmdbTitleMapper titleMapper = new TmdbTitleMapper(
                new TmdbGenreNames(restClient), new TmdbProperties(API_KEY, BASE_URL, IMAGE_BASE_URL, BACKDROP_BASE_URL));
        catalog = new TmdbMediaCatalog(restClient, titleMapper);
    }

    @Test
    void searchTurnsTmdbResultsIntoMoviesAndShows() {
        expectSearch();
        expectGenreLists();

        List<Media> results = catalog.search("inception");

        assertThat(results.get(0)).usingRecursiveComparison().isEqualTo(new Movie(null, 27205, new MediaInfo(
                "Inception", 2010, IMAGE_BASE_URL + "/inception.jpg", List.of(ACTION, SCIENCE_FICTION),
                new PublicRating(8.4, 41000)), null));
        assertThat(results.get(1)).usingRecursiveComparison().isEqualTo(new Show(null, 1396, new MediaInfo(
                "Breaking Bad", 2008, IMAGE_BASE_URL + "/bb.jpg", List.of(DRAMA), null), null));
    }

    @Test
    void searchSkipsPeople() {
        expectSearch();
        expectGenreLists();

        assertThat(catalog.search("inception")).extracting(media -> media.info().title()).doesNotContain("Leonardo DiCaprio");
    }

    @Test
    void searchLeavesMissingYearPosterAndGenresEmpty() {
        expectSearch();
        expectGenreLists();

        MediaInfo unreleased = catalog.search("inception").getLast().info();

        assertThat(unreleased.releaseYear()).isNull();
        assertThat(unreleased.posterUrl()).isNull();
        assertThat(unreleased.genres()).isEmpty();
    }

    @Test
    void searchSendsApiKeyAndQuery() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/search/multi")))
                .andExpect(queryParam("api_key", API_KEY))
                .andExpect(queryParam("query", "inception"))
                .andRespond(withSuccess(SEARCH_RESULTS, APPLICATION_JSON));
        expectGenreLists();

        catalog.search("inception");

        tmdb.verify();
    }

    @ParameterizedTest
    @CsvSource({"star wars,star%20wars", "100% wolf,100%25%20wolf", "{x},%7Bx%7D", "C++,C%2B%2B", "a&b=c,a%26b%3Dc",
            "Амели,%D0%90%D0%BC%D0%B5%D0%BB%D0%B8"})
    void searchEncodesQueryExactlyOnce(String query, String encodedQuery) {
        tmdb.expect(request -> assertThat(request.getURI().getRawQuery())
                        .contains("query=" + encodedQuery + "&"))
                .andRespond(withSuccess("{\"results\": []}", APPLICATION_JSON));

        assertThat(catalog.search(query)).isEmpty();
        tmdb.verify();
    }

    @Test
    void searchSkipsTitlesWithoutName() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/search/multi"))).andRespond(withSuccess("""
                {"results": [{"id": 1, "media_type": "movie", "title": null},
                             {"id": 2, "media_type": "movie", "title": "Named"}]}
                """, APPLICATION_JSON));

        assertThat(catalog.search("named")).extracting(media -> media.info().title()).containsExactly("Named");
    }

    @Test
    void findTreatsPublicRatingOutOfRangeAsUnknown() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/99"))).andRespond(withSuccess(
                "{\"id\": 99, \"title\": \"Odd\", \"vote_average\": 10.5, \"vote_count\": 3}", APPLICATION_JSON));

        assertThat(catalog.find(new MediaKey(99, MediaType.MOVIE)).orElseThrow().info().publicRating()).isNull();
    }

    @Test
    void searchLoadsGenresOnlyOnce() {
        expectSearch();
        expectGenreLists();
        expectSearch();

        catalog.search("inception");
        catalog.search("inception");

        tmdb.verify();
    }

    @Test
    void searchThrowsCatalogUnavailableWhenTmdbRejectsKey() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/search/multi"))).andRespond(withUnauthorizedRequest());

        assertThatThrownBy(() -> catalog.search("inception")).isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    void searchThrowsCatalogUnavailableWhenTmdbFails() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/search/multi")))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> catalog.search("inception")).isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    void findLoadsMovieWithRuntime() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/27205")))
                .andRespond(withSuccess(INCEPTION_DETAILS, APPLICATION_JSON));

        assertThat(catalog.find(new MediaKey(27205, MediaType.MOVIE)).orElseThrow())
                .usingRecursiveComparison()
                .isEqualTo(new Movie(null, 27205, new MediaInfo("Inception", 2010,
                        IMAGE_BASE_URL + "/inception.jpg", List.of(ACTION), new PublicRating(8.4, 41000)), 148));
    }

    @Test
    void findDetailsAddsOverviewAndBackdrop() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/99"))).andRespond(withSuccess(
                "{\"id\": 99, \"title\": \"Dune\", \"overview\": \"Sand.\", \"backdrop_path\": \"/dune.jpg\"}",
                APPLICATION_JSON));

        TitleDetails details = catalog.findDetails(new MediaKey(99, MediaType.MOVIE)).orElseThrow();

        assertThat(details.media().info().title()).isEqualTo("Dune");
        assertThat(details.overview()).isEqualTo("Sand.");
        assertThat(details.backdropUrl()).isEqualTo(BACKDROP_BASE_URL + "/dune.jpg");
    }

    @Test
    void findDetailsTreatsEmptyOverviewAndMissingBackdropAsUnknown() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/99"))).andRespond(withSuccess(
                "{\"id\": 99, \"title\": \"Unreleased\", \"overview\": \"\"}", APPLICATION_JSON));

        TitleDetails details = catalog.findDetails(new MediaKey(99, MediaType.MOVIE)).orElseThrow();

        assertThat(details.overview()).isNull();
        assertThat(details.backdropUrl()).isNull();
    }

    @Test
    void findDetailsReturnsEmptyWhenTmdbDoesNotKnowTitle() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/1"))).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(catalog.findDetails(new MediaKey(1, MediaType.MOVIE))).isEmpty();
    }

    @Test
    void findLoadsShowWithSeasonCount() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/tv/1396")))
                .andRespond(withSuccess(BREAKING_BAD_DETAILS, APPLICATION_JSON));

        Media show = catalog.find(new MediaKey(1396, MediaType.SHOW)).orElseThrow();

        assertThat(show.describeLength()).isEqualTo("5 seasons");
    }

    @Test
    void findTreatsZeroRuntimeAsUnknown() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/99")))
                .andRespond(withSuccess("{\"id\": 99, \"title\": \"Unreleased\", \"runtime\": 0}", APPLICATION_JSON));

        Media movie = catalog.find(new MediaKey(99, MediaType.MOVIE)).orElseThrow();

        assertThat(movie.describeLength()).isEqualTo("Unknown length");
    }

    @ParameterizedTest
    @ValueSource(strings = {"????-01-01", "0000-00-00", "1869-12-31", "2101-01-01", "20"})
    void findTreatsImpossibleReleaseDateAsUnknown(String releaseDate) {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/99"))).andRespond(withSuccess(
                "{\"id\": 99, \"title\": \"Odd\", \"release_date\": \"%s\"}".formatted(releaseDate), APPLICATION_JSON));

        assertThat(catalog.find(new MediaKey(99, MediaType.MOVIE)).orElseThrow().info().releaseYear()).isNull();
    }

    @Test
    void findReturnsEmptyWhenTmdbDoesNotKnowTitle() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/1"))).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(catalog.find(new MediaKey(1, MediaType.MOVIE))).isEmpty();
    }

    @Test
    void findThrowsCatalogUnavailableWhenTmdbFails() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/1")))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> catalog.find(new MediaKey(1, MediaType.MOVIE)))
                .isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    void findSimilarReturnsTitlesOfTheSameType() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/tv/1396/recommendations")))
                .andRespond(withSuccess("""
                        {"results": [{"id": 60059, "name": "Better Call Saul", "genre_ids": [18],
                                      "vote_average": 8.7, "vote_count": 7220}]}
                        """, APPLICATION_JSON));
        expectGenreLists();

        List<Media> similar = catalog.findSimilar(new MediaKey(1396, MediaType.SHOW));

        assertThat(similar).usingRecursiveFieldByFieldElementComparator().containsExactly(new Show(null, 60059,
                new MediaInfo("Better Call Saul", null, null, List.of(DRAMA), new PublicRating(8.7, 7220)), null));
    }

    @Test
    void findPopularReturnsMoviesAndShows() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/popular")))
                .andRespond(withSuccess("{\"results\": [{\"id\": 1, \"title\": \"A movie\"}]}", APPLICATION_JSON));
        tmdb.expect(requestTo(startsWith(BASE_URL + "/tv/popular")))
                .andRespond(withSuccess("{\"results\": [{\"id\": 1, \"name\": \"A show\"}]}", APPLICATION_JSON));

        assertThat(catalog.findPopular()).extracting(Media::key)
                .containsExactly(new MediaKey(1, MediaType.MOVIE), new MediaKey(1, MediaType.SHOW));
    }

    @Test
    void findPopularThrowsCatalogUnavailableWhenTmdbFails() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/movie/popular")))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> catalog.findPopular()).isInstanceOf(CatalogUnavailableException.class);
    }

    private void expectGenreLists() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/genre/movie/list")))
                .andRespond(withSuccess(MOVIE_GENRES, APPLICATION_JSON));
        tmdb.expect(requestTo(startsWith(BASE_URL + "/genre/tv/list")))
                .andRespond(withSuccess(SHOW_GENRES, APPLICATION_JSON));
    }

    private void expectSearch() {
        tmdb.expect(requestTo(startsWith(BASE_URL + "/search/multi")))
                .andRespond(withSuccess(SEARCH_RESULTS, APPLICATION_JSON));
    }
}
