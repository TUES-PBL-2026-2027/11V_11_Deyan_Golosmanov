package bg.tues.sceneit.service;

import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.Media;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Searches the movie and show catalog.
 */
@Service
public class MediaSearchService {

    static final int QUERY_MIN_LENGTH = 2;
    // Real titles are far shorter; the limit stops huge strings from being forwarded to TMDB.
    static final int QUERY_MAX_LENGTH = 100;
    // TMDB cuts its answer off in the middle when the text has characters like these.
    private static final Pattern INVISIBLE_CHARACTERS = Pattern.compile("\\p{Cntrl}+");

    private final MediaCatalog mediaCatalog;

    public MediaSearchService(MediaCatalog mediaCatalog) {
        this.mediaCatalog = mediaCatalog;
    }

    /**
     * @throws InvalidSearchQueryException if the query is too short or too long after cleaning
     */
    public List<Media> search(String query) {
        String cleanQuery = clean(Objects.requireNonNullElse(query, ""));
        if (cleanQuery.length() < QUERY_MIN_LENGTH || cleanQuery.length() > QUERY_MAX_LENGTH) {
            throw new InvalidSearchQueryException(
                    "Search text must be between " + QUERY_MIN_LENGTH + " and " + QUERY_MAX_LENGTH + " characters");
        }
        return mediaCatalog.search(cleanQuery);
    }

    private String clean(String query) {
        return INVISIBLE_CHARACTERS.matcher(query).replaceAll(" ").strip();
    }
}
