package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.TitleDetails;

import java.util.List;
import java.util.Optional;

/**
 * Source of movie and show data. Services depend on this interface, not on TMDB, so the source can be
 * replaced and tests can use a fake. Every method throws {@link CatalogUnavailableException} if the catalog
 * cannot be reached.
 */
public interface MediaCatalog {

    /**
     * Finds movies and shows whose title matches the query, best matches first.
     */
    List<Media> search(String query);

    /**
     * Loads one title with its length, or returns empty if the catalog does not know it.
     */
    Optional<Media> find(MediaKey key);

    /**
     * Loads one title with its description, or returns empty if the catalog does not know it.
     */
    Optional<TitleDetails> findDetails(MediaKey key);

    /**
     * Titles that people who liked the given one also like.
     */
    List<Media> findSimilar(MediaKey key);

    /**
     * Movies and shows that are popular right now.
     */
    List<Media> findPopular();
}
