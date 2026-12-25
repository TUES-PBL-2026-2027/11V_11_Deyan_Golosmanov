package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.repository.UserRepository;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Stores users in the PostgreSQL {@code users} table.
 */
@Repository
public class JdbcUserRepository implements UserRepository {

    // RETURNING gives back the row as stored, including the generated id and the timestamp at database precision.
    private static final String INSERT_USER = """
            INSERT INTO users (username, email, password_hash, created_at)
            VALUES (:username, :email, :passwordHash, :createdAt)
            RETURNING id, username, email, password_hash, created_at
            """;
    private static final String FIND_BY_USERNAME = """
            SELECT id, username, email, password_hash, created_at
            FROM users
            WHERE lower(username) = lower(:username)
            """;
    private static final String EXISTS_BY_USERNAME =
            "SELECT EXISTS (SELECT 1 FROM users WHERE lower(username) = lower(:username))";
    private static final String EXISTS_BY_EMAIL = "SELECT EXISTS (SELECT 1 FROM users WHERE email = :email)";

    private static final RowMapper<User> USER_ROW_MAPPER = (resultSet, rowNumber) -> new User(
            resultSet.getLong("id"),
            resultSet.getString("username"),
            resultSet.getString("email"),
            resultSet.getString("password_hash"),
            resultSet.getObject("created_at", OffsetDateTime.class).toInstant());

    private final JdbcClient jdbcClient;

    public JdbcUserRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public User save(User user) {
        // The PostgreSQL driver maps OffsetDateTime to TIMESTAMPTZ but has no mapping for Instant.
        return jdbcClient.sql(INSERT_USER)
                .param("username", user.username())
                .param("email", user.email())
                .param("passwordHash", user.passwordHash())
                .param("createdAt", user.createdAt().atOffset(ZoneOffset.UTC))
                .query(USER_ROW_MAPPER)
                .single();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jdbcClient.sql(FIND_BY_USERNAME)
                .param("username", username)
                .query(USER_ROW_MAPPER)
                .optional();
    }

    @Override
    public boolean existsByUsername(String username) {
        return jdbcClient.sql(EXISTS_BY_USERNAME)
                .param("username", username)
                .query(Boolean.class)
                .single();
    }

    @Override
    public boolean existsByEmail(String email) {
        return jdbcClient.sql(EXISTS_BY_EMAIL)
                .param("email", email)
                .query(Boolean.class)
                .single();
    }
}
