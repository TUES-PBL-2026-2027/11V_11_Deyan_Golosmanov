package bg.tues.sceneit.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * A registered SceneIt user.
 *
 * @param id           database id, or {@code null} for a user that has not been saved yet
 * @param username     unique public name
 * @param email        unique, lowercase email address
 * @param passwordHash hash of the password; the raw password is never kept
 * @param createdAt    moment the account was created
 */
public record User(Long id, String username, String email, String passwordHash, Instant createdAt) {

    public User {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /**
     * Creates a user that is not saved yet, so the database assigns its id.
     */
    public static User unsaved(String username, String email, String passwordHash, Instant createdAt) {
        return new User(null, username, email, passwordHash, createdAt);
    }

    /**
     * The part of a saved user that others may see.
     */
    public UserProfile profile() {
        return new UserProfile(id, username);
    }

    // The password hash is left out so it never ends up in logs.
    @Override
    public String toString() {
        return "User[id=" + id + ", username=" + username + ", email=" + email + ", createdAt=" + createdAt + "]";
    }
}
