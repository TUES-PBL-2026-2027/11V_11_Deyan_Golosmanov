package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Reads a watch log from any query that selects {@link #COLUMNS} from {@code watch_logs w} joined with
 * {@code media m}.
 */
class WatchLogRowMapper implements RowMapper<WatchLog> {

    static final String COLUMNS = """
            w.id AS log_id, w.user_id, w.status, w.rating, w.comment, w.watched_at,
            w.created_at AS log_created_at, w.updated_at AS log_updated_at,
            """ + MediaRowMapper.COLUMNS;

    private final MediaRowMapper mediaRowMapper = new MediaRowMapper();

    @Override
    public WatchLog mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        return new WatchLog(
                resultSet.getLong("log_id"),
                resultSet.getLong("user_id"),
                mediaRowMapper.mapRow(resultSet, rowNumber),
                entry(resultSet),
                instant(resultSet, "log_created_at"),
                instant(resultSet, "log_updated_at"));
    }

    private WatchEntry entry(ResultSet resultSet) throws SQLException {
        Integer rating = resultSet.getObject("rating", Integer.class);
        return new WatchEntry(
                WatchStatus.valueOf(resultSet.getString("status")),
                rating == null ? null : new Rating(rating),
                resultSet.getObject("watched_at", LocalDate.class),
                resultSet.getString("comment"));
    }

    private Instant instant(ResultSet resultSet, String column) throws SQLException {
        return resultSet.getObject(column, OffsetDateTime.class).toInstant();
    }
}
