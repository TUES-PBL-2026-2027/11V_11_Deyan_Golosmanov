package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.Comment;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.repository.CommentRepository;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/**
 * Stores comments in the {@code comments} table.
 */
@Repository
public class JdbcCommentRepository implements CommentRepository {

    private static final String INSERT_COMMENT = """
            INSERT INTO comments (watch_log_id, author_id, text, created_at)
            VALUES (:watchLogId, :authorId, :text, :createdAt)
            RETURNING id
            """;
    private static final String SELECT_COMMENTS = """
            SELECT c.id, c.watch_log_id, c.author_id, u.username, c.text, c.created_at
            FROM comments c
            JOIN users u ON u.id = c.author_id
            """;
    private static final String FIND_BY_ID = SELECT_COMMENTS + "WHERE c.id = :id";
    private static final String FIND_BY_WATCH_LOG_ID = SELECT_COMMENTS + """
            WHERE c.watch_log_id = :watchLogId
            ORDER BY c.created_at, c.id
            """;
    private static final String DELETE_BY_ID = "DELETE FROM comments WHERE id = :id";

    private static final RowMapper<Comment> COMMENT_ROW_MAPPER = (resultSet, rowNumber) -> new Comment(
            resultSet.getLong("id"),
            resultSet.getLong("watch_log_id"),
            new UserProfile(resultSet.getLong("author_id"), resultSet.getString("username")),
            resultSet.getString("text"),
            resultSet.getObject("created_at", OffsetDateTime.class).toInstant());

    private final JdbcClient jdbcClient;

    public JdbcCommentRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    @Transactional
    public Comment save(Comment comment) {
        long id = jdbcClient.sql(INSERT_COMMENT)
                .param("watchLogId", comment.watchLogId())
                .param("authorId", comment.author().id())
                .param("text", comment.text())
                .param("createdAt", comment.createdAt().atOffset(ZoneOffset.UTC))
                .query(Long.class)
                .single();
        return findById(id).orElseThrow();
    }

    @Override
    public Optional<Comment> findById(long id) {
        return jdbcClient.sql(FIND_BY_ID).param("id", id).query(COMMENT_ROW_MAPPER).optional();
    }

    @Override
    public List<Comment> findByWatchLogId(long watchLogId) {
        return jdbcClient.sql(FIND_BY_WATCH_LOG_ID)
                .param("watchLogId", watchLogId)
                .query(COMMENT_ROW_MAPPER)
                .list();
    }

    @Override
    public void deleteById(long id) {
        jdbcClient.sql(DELETE_BY_ID).param("id", id).update();
    }
}
