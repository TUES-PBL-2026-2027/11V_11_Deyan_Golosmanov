package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.MediaSummary;

import java.util.List;

/**
 * Source of movie and show data. Services depend on this interface, not on TMDB, so the source can be
 * replaced and tests can use a fake.
 */
public interface MediaCatalog {

    /**
     * Finds movies and shows whose title matches the query, best matches first.
     *
     * @throws CatalogUnavailableException if the catalog cannot be reached
     */
    List<MediaSummary> search(String query);
}
