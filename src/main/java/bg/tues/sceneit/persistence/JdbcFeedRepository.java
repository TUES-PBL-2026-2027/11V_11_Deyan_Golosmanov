package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.repository.FeedRepository;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * Reads each list with a single query, no matter how many friends and logs there are.
 */
@Repository
public class JdbcFeedRepository implements FeedRepository {

    private static final String SELECT_WATCHED = "SELECT " + WatchLogRowMapper.COLUMNS + """
            , u.username,
            (SELECT COUNT(*) FROM comments c WHERE c.watch_log_id = w.id) AS comment_count
            FROM watch_logs w
            JOIN media m ON m.id = w.media_id
            JOIN users u ON u.id = w.user_id
            WHERE w.user_id IN (:userIds) AND w.status = 'WATCHED'
            """;
    private static final String NEWEST_FIRST = " ORDER BY w.updated_at DESC, w.id DESC";
    private static final String FIND_WATCHED = SELECT_WATCHED + NEWEST_FIRST + " LIMIT :limit OFFSET :offset";
    private static final String FIND_WATCHED_TITLE =
            SELECT_WATCHED + " AND m.tmdb_id = :tmdbId AND m.media_type = :type" + NEWEST_FIRST;

    private static final WatchLogRowMapper LOG_ROW_MAPPER = new WatchLogRowMapper();
    private static final RowMapper<FeedEntry> FEED_ROW_MAPPER = (resultSet, rowNumber) -> {
        WatchLog log = LOG_ROW_MAPPER.mapRow(resultSet, rowNumber);
        UserProfile author = new UserProfile(log.userId(), resultSet.getString("username"));
        return new FeedEntry(author, log, resultSet.getInt("comment_count"));
    };

    private final JdbcClient jdbcClient;

    public JdbcFeedRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<FeedEntry> findWatched(Collection<Long> userIds, long offset, int limit) {
        // PostgreSQL rejects an empty IN list.
        if (userIds.isEmpty()) {
            return List.of();
        }
        return jdbcClient.sql(FIND_WATCHED)
                .param("userIds", userIds)
                .param("limit", limit)
                .param("offset", offset)
                .query(FEED_ROW_MAPPER)
                .list();
    }

    @Override
    public List<FeedEntry> findWatchedTitle(Collection<Long> userIds, MediaKey key) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        return jdbcClient.sql(FIND_WATCHED_TITLE)
                .param("userIds", userIds)
                .param("tmdbId", key.tmdbId())
                .param("type", key.type().name())
                .query(FEED_ROW_MAPPER)
                .list();
    }
}
