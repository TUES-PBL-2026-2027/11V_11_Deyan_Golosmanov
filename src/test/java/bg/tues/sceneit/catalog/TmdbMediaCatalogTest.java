package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.MediaSummary;
import bg.tues.sceneit.domain.MediaType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
               "poster_path": "/inception.jpg", "genre_ids": [28, 878]},
              {"id": 1396, "media_type": "tv", "name": "Breaking Bad", "first_air_date": "2008-01-20",
               "poster_path": "/bb.jpg", "genre_ids": [18]},
              {"id": 6193, "media_type": "person", "name": "Leonardo DiCaprio"},
              {"id": 99, "media_type": "movie", "title": "Unreleased", "release_date": "", "poster_path": null}
            ]}
            """;

    private MockRestServiceServer tmdb;
    private TmdbMediaCatalog catalog;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestInterceptor(new TmdbApiKeyInterceptor(API_KEY));
        tmdb = MockRestServiceServer.bindTo(builder).build();
        catalog = new TmdbMediaCatalog(builder.build(), new TmdbProperties(API_KEY, BASE_URL, IMAGE_BASE_URL));
    }

    @Test
    void searchTurnsTmdbMoviesAndShowsIntoSummaries() {
        expectSearch();
        expectGenreLists();

        List<MediaSummary> results = catalog.search("inception");

        assertThat(results).first().isEqualTo(new MediaSummary(
                27205, MediaType.MOVIE, "Inception", 2010, IMAGE_BASE_URL + "/inception.jpg",
                List.of("Action", "Science Fiction")));
        assertThat(results.get(1)).isEqualTo(new MediaSummary(
                1396, MediaType.SHOW, "Breaking Bad", 2008, IMAGE_BASE_URL + "/bb.jpg", List.of("Drama")));
    }

    @Test
    void searchSkipsPeople() {
        expectSearch();
        expectGenreLists();

        assertThat(catalog.search("inception")).extracting(MediaSummary::title).doesNotContain("Leonardo DiCaprio");
    }

    @Test
    void searchLeavesMissingYearPosterAndGenresEmpty() {
        expectSearch();
        expectGenreLists();

        MediaSummary unreleased = catalog.search("inception").getLast();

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
