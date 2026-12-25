package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.FriendshipStatus;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.repository.FriendshipRepository;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

/**
 * Stores friend requests and friendships in the PostgreSQL {@code friendships} table.
 */
@Repository
public class JdbcFriendshipRepository implements FriendshipRepository {

    // Joins users twice for the public usernames only, so email addresses and password hashes are never read.
    private static final String SELECT_FRIENDSHIPS = """
            SELECT f.id,
                   f.requester_id,
                   requester.username AS requester_username,
                   f.addressee_id,
                   addressee.username AS addressee_username,
                   f.status,
                   f.created_at,
                   f.responded_at
            FROM friendships f
            JOIN users requester ON requester.id = f.requester_id
            JOIN users addressee ON addressee.id = f.addressee_id
            """;
    private static final String INSERT_FRIENDSHIP = """
            INSERT INTO friendships (requester_id, addressee_id, status, created_at, responded_at)
            VALUES (:requesterId, :addresseeId, :status, :createdAt, :respondedAt)
            RETURNING id
            """;
    private static final String UPDATE_FRIENDSHIP = """
            UPDATE friendships
            SET requester_id = :requesterId,
                addressee_id = :addresseeId,
                status = :status,
                created_at = :createdAt,
                responded_at = :respondedAt
            WHERE id = :id
            RETURNING id
            """;
    private static final String FIND_BY_ID = SELECT_FRIENDSHIPS + """
            WHERE f.id = :id
            """;
    // Matches the uq_friendships_pair expression index and finds the row regardless of who sent the request.
    private static final String FIND_BETWEEN = SELECT_FRIENDSHIPS + """
            WHERE LEAST(f.requester_id, f.addressee_id) = LEAST(:userId, :otherUserId)
              AND GREATEST(f.requester_id, f.addressee_id) = GREATEST(:userId, :otherUserId)
            """;
    private static final String FIND_BY_USER_AND_STATUS = SELECT_FRIENDSHIPS + """
            WHERE (f.requester_id = :userId OR f.addressee_id = :userId)
              AND f.status = :status
            ORDER BY f.created_at DESC, f.id DESC
            """;
    private static final String DELETE_BY_ID = "DELETE FROM friendships WHERE id = :id";

    private static final RowMapper<Friendship> FRIENDSHIP_ROW_MAPPER = (resultSet, rowNumber) -> {
        OffsetDateTime respondedAt = resultSet.getObject("responded_at", OffsetDateTime.class);
        return new Friendship(
                resultSet.getLong("id"),
                new UserProfile(resultSet.getLong("requester_id"), resultSet.getString("requester_username")),
                new UserProfile(resultSet.getLong("addressee_id"), resultSet.getString("addressee_username")),
                FriendshipStatus.valueOf(resultSet.getString("status")),
                resultSet.getObject("created_at", OffsetDateTime.class).toInstant(),
                respondedAt == null ? null : respondedAt.toInstant());
    };

    private final JdbcClient jdbcClient;

    public JdbcFriendshipRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    @Transactional
    public Friendship save(Friendship friendship) {
        long id = friendship.id() == null ? insert(friendship) : update(friendship);
        return findById(id).orElseThrow();
    }

    @Override
    public Optional<Friendship> findById(long id) {
        return jdbcClient.sql(FIND_BY_ID)
                .param("id", id)
                .query(FRIENDSHIP_ROW_MAPPER)
                .optional();
    }

    @Override
    public Optional<Friendship> findBetween(long userId, long otherUserId) {
        return jdbcClient.sql(FIND_BETWEEN)
                .param("userId", userId)
                .param("otherUserId", otherUserId)
                .query(FRIENDSHIP_ROW_MAPPER)
                .optional();
    }

    @Override
    public List<Friendship> findByUserIdAndStatus(long userId, FriendshipStatus status) {
        return jdbcClient.sql(FIND_BY_USER_AND_STATUS)
                .param("userId", userId)
                .param("status", status.name())
                .query(FRIENDSHIP_ROW_MAPPER)
                .list();
    }

    @Override
    public void deleteById(long id) {
        jdbcClient.sql(DELETE_BY_ID)
                .param("id", id)
                .update();
    }

    private long insert(Friendship friendship) {
        return bindColumns(jdbcClient.sql(INSERT_FRIENDSHIP), friendship)
                .query(Long.class)
                .single();
    }

    private long update(Friendship friendship) {
        return bindColumns(jdbcClient.sql(UPDATE_FRIENDSHIP), friendship)
                .param("id", friendship.id())
                .query(Long.class)
                .single();
    }

    private JdbcClient.StatementSpec bindColumns(JdbcClient.StatementSpec statement, Friendship friendship) {
        return statement
                .param("requesterId", friendship.requester().id())
                .param("addresseeId", friendship.addressee().id())
                .param("status", friendship.status().name())
                .param("createdAt", toOffsetDateTime(friendship.createdAt()))
                .param("respondedAt", toOffsetDateTime(friendship.respondedAt()));
    }

    private static OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
