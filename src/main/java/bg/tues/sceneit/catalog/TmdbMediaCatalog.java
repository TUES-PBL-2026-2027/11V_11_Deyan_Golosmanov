package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.TitleDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Adapter from the TMDB API to the {@link MediaCatalog} interface: it calls TMDB and returns SceneIt's own
 * {@link Media} objects.
 */
@Component
public class TmdbMediaCatalog implements MediaCatalog {

    private static final String SEARCH_PATH = "/search/multi";
    private static final String DETAILS_PATH = "/{type}/{id}";
    private static final String RECOMMENDATIONS_PATH = "/{type}/{id}/recommendations";
    private static final String POPULAR_PATH = "/{type}/popular";
    private static final String TMDB_MOVIE = "movie";
    private static final String TMDB_SHOW = "tv";

    private final RestClient restClient;
    private final TmdbTitleMapper titleMapper;

    TmdbMediaCatalog(RestClient tmdbRestClient, TmdbTitleMapper titleMapper) {
        this.restClient = tmdbRestClient;
        this.titleMapper = titleMapper;
    }

    @Override
    public List<Media> search(String query) {
        try {
            TmdbTitleList titles = restClient.get()
                    .uri(uri -> uri.path(SEARCH_PATH)
                            // a placeholder, so that signs such as { or + in the text are encoded as text
                            .queryParam("query", "{query}")
                            .queryParam("include_adult", false)
                            .build(query))
                    .retrieve()
                    .body(TmdbTitleList.class);
            return Objects.requireNonNull(titles).results().stream()
                    .map(this::toMediaIfLoggable)
                    .flatMap(Optional::stream)
                    .toList();
        } catch (RestClientException exception) {
            throw new CatalogUnavailableException(exception);
        }
    }

    @Override
    public Optional<Media> find(MediaKey key) {
        return fetch(key).flatMap(title -> titleMapper.toMedia(title, key.type()));
    }

    @Override
    public Optional<TitleDetails> findDetails(MediaKey key) {
        return fetch(key).flatMap(title -> titleMapper.toDetails(title, key.type()));
    }

    private Optional<TmdbTitle> fetch(MediaKey key) {
        try {
            TmdbTitle title = restClient.get()
                    .uri(DETAILS_PATH, tmdbName(key.type()), key.tmdbId())
                    .retrieve()
                    .body(TmdbTitle.class);
            return Optional.of(Objects.requireNonNull(title));
        } catch (HttpClientErrorException.NotFound titleDoesNotExist) {
            return Optional.empty();
        } catch (RestClientException exception) {
            throw new CatalogUnavailableException(exception);
        }
    }

    @Override
    public List<Media> findSimilar(MediaKey key) {
        return findTitles(key.type(), RECOMMENDATIONS_PATH, tmdbName(key.type()), key.tmdbId());
    }

    @Override
    public List<Media> findPopular() {
        return Arrays.stream(MediaType.values())
                .flatMap(type -> findTitles(type, POPULAR_PATH, tmdbName(type)).stream())
                .toList();
    }

    private List<Media> findTitles(MediaType type, String path, Object... pathVariables) {
        try {
            TmdbTitleList titles = restClient.get().uri(path, pathVariables).retrieve().body(TmdbTitleList.class);
            return Objects.requireNonNull(titles).results().stream()
                    .map(title -> titleMapper.toMedia(title, type))
                    .flatMap(Optional::stream)
                    .toList();
        } catch (RestClientException exception) {
            throw new CatalogUnavailableException(exception);
        }
    }

    // Search also returns people, which cannot be logged, so anything that is not a movie or show is skipped.
    private Optional<Media> toMediaIfLoggable(TmdbTitle title) {
        return switch (Objects.requireNonNullElse(title.mediaType(), "")) {
            case TMDB_MOVIE -> titleMapper.toMedia(title, MediaType.MOVIE);
            case TMDB_SHOW -> titleMapper.toMedia(title, MediaType.SHOW);
            default -> Optional.empty();
        };
    }

    private String tmdbName(MediaType type) {
        return switch (type) {
            case MOVIE -> TMDB_MOVIE;
            case SHOW -> TMDB_SHOW;
        };
    }
}
