package bg.tues.sceneit.repository;

import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.FriendshipStatus;

import java.util.List;
import java.util.Optional;

/**
 * Storage for friend requests and friendships. There is at most one per pair of users.
 */
public interface FriendshipRepository {

    /**
     * Inserts a friendship without an id, or updates the stored one with the same id, and returns it as stored.
     */
    Friendship save(Friendship friendship);

    Optional<Friendship> findById(long id);

    /**
     * The friendship between two users, no matter who asked.
     */
    Optional<Friendship> findBetween(long userId, long otherUserId);

    /**
     * Friendships with the given status where the user is on either side.
     */
    List<Friendship> findByUserIdAndStatus(long userId, FriendshipStatus status);

    void deleteById(long id);
}
