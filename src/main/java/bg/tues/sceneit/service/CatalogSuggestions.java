package bg.tues.sceneit.service;

import bg.tues.sceneit.catalog.CatalogUnavailableException;
import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.WatchLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Asks the catalog for titles the user may like.
 */
@Component
public class CatalogSuggestions {

    private static final int FAVOURITE_COUNT = 3;
    private static final int MIN_FAVOURITE_RATING = 6;
    private static final Comparator<WatchLog> BEST_RATED_FIRST =
            Comparator.comparingInt((WatchLog log) -> log.entry().rating().value()).reversed();

    private static final Logger log = LoggerFactory.getLogger(CatalogSuggestions.class);

    private final MediaCatalog mediaCatalog;

    public CatalogSuggestions(MediaCatalog mediaCatalog) {
        this.mediaCatalog = mediaCatalog;
    }

    /**
     * Titles similar to the ones the user liked most, or popular titles if there are none. Returns nothing if the
     * catalog is down, because friends' titles can still be recommended without it.
     *
     * @param ratedLogs the user's logs that have a {@link Rating}
     */
    public List<Media> findFor(List<WatchLog> ratedLogs) {
        try {
            List<Media> similarTitles = findSimilarToFavourites(ratedLogs);
            return similarTitles.isEmpty() ? mediaCatalog.findPopular() : similarTitles;
        } catch (CatalogUnavailableException exception) {
            log.warn("Recommending without catalog suggestions", exception);
            return List.of();
        }
    }

    private List<Media> findSimilarToFavourites(List<WatchLog> ratedLogs) {
        return ratedLogs.stream()
                .filter(log -> log.entry().rating().value() >= MIN_FAVOURITE_RATING)
                .sorted(BEST_RATED_FIRST)
                .limit(FAVOURITE_COUNT)
                .flatMap(favourite -> mediaCatalog.findSimilar(favourite.media().key()).stream())
                .toList();
    }
}
