package bg.tues.sceneit.controller;

import jakarta.validation.constraints.NotBlank;

/**
 * Body for sending a friend request to another user by username.
 */
public record SendFriendRequest(
        @NotBlank(message = "Username is required") String username) {
}
