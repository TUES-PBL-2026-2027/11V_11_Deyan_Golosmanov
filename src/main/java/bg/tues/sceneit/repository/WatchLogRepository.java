package bg.tues.sceneit.repository;

import bg.tues.sceneit.domain.WatchLog;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Storage for watch logs. Every returned log carries its full title, including genres.
 */
public interface WatchLogRepository {

    /**
     * Saves a log and returns it as stored. If the user already has a log for the title, that log is updated.
     */
    WatchLog save(WatchLog watchLog);

    Optional<WatchLog> findById(long id);

    /**
     * All logs of the given users, most recently updated first.
     */
    List<WatchLog> findByUserIds(Collection<Long> userIds);

    void deleteById(long id);
}
