package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.MediaSummary;
import bg.tues.sceneit.domain.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Adapter from the TMDB API to the {@link MediaCatalog} interface: it calls TMDB and turns TMDB's JSON into
 * SceneIt's own {@link MediaSummary} objects.
 */
@Component
public class TmdbMediaCatalog implements MediaCatalog {

    private static final String SEARCH_PATH = "/search/multi";
    private static final String MOVIE_GENRES_PATH = "/genre/movie/list";
    private static final String SHOW_GENRES_PATH = "/genre/tv/list";
    private static final String TMDB_MOVIE = "movie";
    private static final String TMDB_SHOW = "tv";
    private static final int YEAR_LENGTH = 4;

    private final RestClient restClient;
    private final String imageBaseUrl;
    // Genre names almost never change, so they are loaded once instead of on every search.
    private volatile Map<Integer, String> genreNames;

    public TmdbMediaCatalog(RestClient tmdbRestClient, TmdbProperties properties) {
        this.restClient = tmdbRestClient;
        this.imageBaseUrl = properties.imageBaseUrl();
    }

    @Override
    public List<MediaSummary> search(String query) {
        try {
            TmdbSearchResponse response = restClient.get()
                    .uri(uri -> uri.path(SEARCH_PATH)
                            .queryParam("query", query)
                            .queryParam("include_adult", false)
                            .build())
                    .retrieve()
                    .body(TmdbSearchResponse.class);
            return toSummaries(Objects.requireNonNull(response));
        } catch (RestClientException exception) {
            throw new CatalogUnavailableException(exception);
        }
    }

    private List<MediaSummary> toSummaries(TmdbSearchResponse response) {
        Map<Integer, String> names = genreNames();
        return response.results().stream()
                .map(result -> toSummary(result, names))
                .flatMap(Optional::stream)
                .toList();
    }

    // Search also returns people, which cannot be logged, so anything that is not a movie or show is skipped.
    private Optional<MediaSummary> toSummary(TmdbSearchResponse.Result result, Map<Integer, String> names) {
        return switch (Objects.requireNonNullElse(result.mediaType(), "")) {
            case TMDB_MOVIE -> Optional.of(summary(result, MediaType.MOVIE, result.title(), result.releaseDate(), names));
            case TMDB_SHOW -> Optional.of(summary(result, MediaType.SHOW, result.name(), result.firstAirDate(), names));
            default -> Optional.empty();
        };
    }

    private MediaSummary summary(TmdbSearchResponse.Result result,
                                 MediaType type,
                                 String title,
                                 String releaseDate,
                                 Map<Integer, String> names) {
        return new MediaSummary(
                result.id(),
                type,
                title,
                releaseYear(releaseDate),
                posterUrl(result.posterPath()),
                genreNamesFor(result.genreIds(), names));
    }

    private Integer releaseYear(String date) {
        if (date == null || date.length() < YEAR_LENGTH) {
            return null;
        }
        return Integer.valueOf(date.substring(0, YEAR_LENGTH));
    }

    private String posterUrl(String posterPath) {
        return posterPath == null ? null : imageBaseUrl + posterPath;
    }

    private List<String> genreNamesFor(List<Integer> genreIds, Map<Integer, String> names) {
        if (genreIds == null) {
            return List.of();
        }
        return genreIds.stream()
                .map(names::get)
                .filter(Objects::nonNull)
                .toList();
    }

    // Two requests may both load the genres on first use; that only costs an extra call, so no lock is needed.
    private Map<Integer, String> genreNames() {
        Map<Integer, String> names = genreNames;
        if (names == null) {
            names = loadGenreNames();
            genreNames = names;
        }
        return names;
    }

    private Map<Integer, String> loadGenreNames() {
        Map<Integer, String> names = new HashMap<>();
        addGenres(MOVIE_GENRES_PATH, names);
        addGenres(SHOW_GENRES_PATH, names);
        return Map.copyOf(names);
    }

    private void addGenres(String path, Map<Integer, String> names) {
        TmdbGenreList genreList = restClient.get().uri(path).retrieve().body(TmdbGenreList.class);
        Objects.requireNonNull(genreList).genres().forEach(genre -> names.put(genre.id(), genre.name()));
    }
}
