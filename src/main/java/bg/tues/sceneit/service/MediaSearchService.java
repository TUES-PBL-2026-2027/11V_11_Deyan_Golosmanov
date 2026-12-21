package bg.tues.sceneit.service;

import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.MediaSummary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * Searches the movie and show catalog.
 */
@Service
public class MediaSearchService {

    static final int QUERY_MIN_LENGTH = 2;
    // Real titles are far shorter; the limit stops huge strings from being forwarded to TMDB.
    static final int QUERY_MAX_LENGTH = 100;

    private final MediaCatalog mediaCatalog;

    public MediaSearchService(MediaCatalog mediaCatalog) {
        this.mediaCatalog = mediaCatalog;
    }

    /**
     * @throws InvalidSearchQueryException if the query is too short or too long after trimming
     */
    public List<MediaSummary> search(String query) {
        String trimmedQuery = Objects.requireNonNullElse(query, "").strip();
        if (trimmedQuery.length() < QUERY_MIN_LENGTH || trimmedQuery.length() > QUERY_MAX_LENGTH) {
            throw new InvalidSearchQueryException(
                    "Search text must be between " + QUERY_MIN_LENGTH + " and " + QUERY_MAX_LENGTH + " characters");
        }
        return mediaCatalog.search(trimmedQuery);
    }
}
