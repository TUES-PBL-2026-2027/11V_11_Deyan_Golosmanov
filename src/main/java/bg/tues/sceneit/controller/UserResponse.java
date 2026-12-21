package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.User;

import java.time.Instant;

/**
 * Public view of a user. It has no password hash field, so the hash can never leak through the API.
 */
public record UserResponse(Long id, String username, String email, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.id(), user.username(), user.email(), user.createdAt());
    }
}
