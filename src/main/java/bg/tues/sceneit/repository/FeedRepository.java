package bg.tues.sceneit.repository;

import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.MediaKey;

import java.util.Collection;
import java.util.List;

/**
 * Reads watch logs together with their author and number of comments.
 */
public interface FeedRepository {

    /**
     * WATCHED logs of the given users, most recently updated first. Watchlist entries are left out.
     *
     * @param offset number of entries to skip
     * @param limit  most entries to return
     */
    List<FeedEntry> findWatched(Collection<Long> userIds, long offset, int limit);

    /**
     * WATCHED logs of one title by the given users, most recently updated first.
     */
    List<FeedEntry> findWatchedTitle(Collection<Long> userIds, MediaKey key);
}
