package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.repository.WatchLogRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Stores watch logs in the {@code watch_logs} table.
 */
@Repository
public class JdbcWatchLogRepository implements WatchLogRepository {

    // One statement for both cases, so two requests at once cannot create two logs for the same title.
    private static final String SAVE = """
            INSERT INTO watch_logs (user_id, media_id, status, rating, comment, watched_at)
            VALUES (:userId, :mediaId, :status, :rating, :comment, :watchedAt)
            ON CONFLICT (user_id, media_id) DO UPDATE
            SET status = EXCLUDED.status,
                rating = EXCLUDED.rating,
                comment = EXCLUDED.comment,
                watched_at = EXCLUDED.watched_at,
                updated_at = now()
            RETURNING id
            """;
    private static final String SELECT_LOGS = "SELECT " + WatchLogRowMapper.COLUMNS + """
            FROM watch_logs w
            JOIN media m ON m.id = w.media_id
            """;
    private static final String FIND_BY_ID = SELECT_LOGS + "WHERE w.id = :id";
    private static final String FIND_BY_USER_IDS = SELECT_LOGS + """
            WHERE w.user_id IN (:userIds)
            ORDER BY w.updated_at DESC, w.id DESC
            """;
    private static final String DELETE_BY_ID = "DELETE FROM watch_logs WHERE id = :id";

    private static final WatchLogRowMapper LOG_ROW_MAPPER = new WatchLogRowMapper();

    private final JdbcClient jdbcClient;

    public JdbcWatchLogRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    @Transactional
    public WatchLog save(WatchLog watchLog) {
        WatchEntry entry = watchLog.entry();
        long id = jdbcClient.sql(SAVE)
                .param("userId", watchLog.userId())
                .param("mediaId", watchLog.media().id())
                .param("status", entry.status().name())
                .param("rating", entry.rating() == null ? null : entry.rating().value())
                .param("comment", entry.comment())
                .param("watchedAt", entry.watchedAt())
                .query(Long.class)
                .single();
        return findById(id).orElseThrow();
    }

    @Override
    public Optional<WatchLog> findById(long id) {
        return jdbcClient.sql(FIND_BY_ID).param("id", id).query(LOG_ROW_MAPPER).optional();
    }

    @Override
    public List<WatchLog> findByUserIds(Collection<Long> userIds) {
        // PostgreSQL rejects an empty IN list.
        if (userIds.isEmpty()) {
            return List.of();
        }
        return jdbcClient.sql(FIND_BY_USER_IDS).param("userIds", userIds).query(LOG_ROW_MAPPER).list();
    }

    @Override
    public void deleteById(long id) {
        jdbcClient.sql(DELETE_BY_ID).param("id", id).update();
    }
}
