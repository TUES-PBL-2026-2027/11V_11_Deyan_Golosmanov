package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Rating;

import java.util.Map;
import java.util.Objects;

/**
 * One friend's ratings keyed by title.
 */
public record FriendRatings(String username, Map<MediaKey, Rating> ratings) {

    public FriendRatings {
        Objects.requireNonNull(username, "username");
        if (username.isBlank()) {
            throw new IllegalArgumentException("username must not be blank");
        }
        Objects.requireNonNull(ratings, "ratings");
        ratings = Map.copyOf(ratings);
    }
}
