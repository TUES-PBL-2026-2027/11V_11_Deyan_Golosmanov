package bg.tues.sceneit.domain;

import java.util.Objects;

/**
 * The part of a user that other users may see. It has no email, so an email cannot leak through it.
 */
public record UserProfile(long id, String username) {

    public UserProfile {
        Objects.requireNonNull(username, "username");
    }
}
