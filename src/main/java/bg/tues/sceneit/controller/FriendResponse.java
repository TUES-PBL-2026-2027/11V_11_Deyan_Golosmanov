package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.UserProfile;

/**
 * Public view of an accepted friend. It carries no email address so private account details never leak.
 */
public record FriendResponse(long id, String username) {

    public static FriendResponse from(UserProfile profile) {
        return new FriendResponse(profile.id(), profile.username());
    }
}
