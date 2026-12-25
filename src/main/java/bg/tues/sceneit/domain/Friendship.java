package bg.tues.sceneit.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * A friend request between two users and its answer. Every change returns a new object.
 *
 * @param id          database id, or {@code null} for a request that has not been saved yet
 * @param respondedAt moment of the answer; {@code null} exactly while the request is pending
 */
public record Friendship(Long id,
                         UserProfile requester,
                         UserProfile addressee,
                         FriendshipStatus status,
                         Instant createdAt,
                         Instant respondedAt) {

    public Friendship {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(addressee, "addressee");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        if (requester.id() == addressee.id()) {
            throw new DomainRuleException("You cannot send a friend request to yourself");
        }
        if ((status == FriendshipStatus.PENDING) != (respondedAt == null)) {
            throw new DomainRuleException("A friend request has an answer time exactly when it has been answered");
        }
    }

    public static Friendship request(UserProfile requester, UserProfile addressee, Instant now) {
        return new Friendship(null, requester, addressee, FriendshipStatus.PENDING, now, null);
    }

    public Friendship accept(Instant now) {
        return answer(FriendshipStatus.ACCEPTED, now);
    }

    public Friendship decline(Instant now) {
        return answer(FriendshipStatus.DECLINED, now);
    }

    /**
     * Asks again after a decline. The id is kept because the database allows one row per pair of users.
     */
    public Friendship requestAgain(UserProfile newRequester, UserProfile newAddressee, Instant now) {
        if (status != FriendshipStatus.DECLINED) {
            throw new DomainRuleException("Only a declined friend request can be sent again");
        }
        return new Friendship(id, newRequester, newAddressee, FriendshipStatus.PENDING, now, null);
    }

    /**
     * The person on the other side of the friendship from the given user.
     */
    public UserProfile friendOf(long userId) {
        return requester.id() == userId ? addressee : requester;
    }

    private Friendship answer(FriendshipStatus answer, Instant now) {
        if (status != FriendshipStatus.PENDING) {
            throw new DomainRuleException("This friend request has already been answered");
        }
        return new Friendship(id, requester, addressee, answer, createdAt, now);
    }
}
