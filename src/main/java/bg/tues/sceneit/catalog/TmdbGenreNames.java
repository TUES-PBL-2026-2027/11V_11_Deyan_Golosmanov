package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.Genre;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Turns TMDB genre ids into genres with names. Lists of titles only carry the ids.
 */
@Component
class TmdbGenreNames {

    private static final String MOVIE_GENRES_PATH = "/genre/movie/list";
    private static final String SHOW_GENRES_PATH = "/genre/tv/list";

    private final RestClient restClient;
    // Genre names almost never change, so they are loaded once instead of on every request.
    private volatile Map<Integer, Genre> genresById;

    TmdbGenreNames(RestClient tmdbRestClient) {
        this.restClient = tmdbRestClient;
    }

    List<Genre> genresFor(List<Integer> genreIds) {
        Map<Integer, Genre> genres = genresById();
        return genreIds.stream()
                .map(genres::get)
                .filter(Objects::nonNull)
                .toList();
    }

    // Two requests may both load the genres on first use; that only costs an extra call, so no lock is needed.
    private Map<Integer, Genre> genresById() {
        Map<Integer, Genre> genres = genresById;
        if (genres == null) {
            genres = loadGenres();
            genresById = genres;
        }
        return genres;
    }

    private Map<Integer, Genre> loadGenres() {
        Map<Integer, Genre> genres = new HashMap<>();
        addGenres(MOVIE_GENRES_PATH, genres);
        addGenres(SHOW_GENRES_PATH, genres);
        return Map.copyOf(genres);
    }

    private void addGenres(String path, Map<Integer, Genre> genres) {
        TmdbGenreList genreList = restClient.get().uri(path).retrieve().body(TmdbGenreList.class);
        Objects.requireNonNull(genreList).genres()
                .forEach(genre -> genres.put(genre.id(), new Genre(genre.id(), genre.name())));
    }
}
