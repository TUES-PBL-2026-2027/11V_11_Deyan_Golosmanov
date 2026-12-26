package bg.tues.sceneit.repository;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;

import java.util.Optional;

/**
 * Storage for the titles that users have logged.
 */
public interface MediaRepository {

    Optional<Media> findByKey(MediaKey key);

    /**
     * Saves a title with its genres and returns it with the id assigned by the storage. A title that is already
     * stored under the same key is refreshed instead of duplicated.
     */
    Media save(Media media);
}
