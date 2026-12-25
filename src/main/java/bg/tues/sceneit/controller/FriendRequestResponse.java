package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.FriendshipStatus;

import java.time.Instant;

/**
 * Public view of a friend request. Both sides are identified by username only, never by email.
 */
public record FriendRequestResponse(long id,
                                    String requester,
                                    String addressee,
                                    FriendshipStatus status,
                                    Instant createdAt,
                                    Instant respondedAt) {

    public static FriendRequestResponse from(Friendship friendship) {
        return new FriendRequestResponse(
                friendship.id(),
                friendship.requester().username(),
                friendship.addressee().username(),
                friendship.status(),
                friendship.createdAt(),
                friendship.respondedAt());
    }
}
