package bg.tues.sceneit.controller;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of a registration request. Only presence is checked here; the account rules live in the service.
 */
public record RegisterUserRequest(
        @NotBlank(message = "Username is required") String username,
        @NotBlank(message = "Email is required") String email,
        @NotBlank(message = "Password is required") String password) {

    // Keeps the raw password out of logs and error messages.
    @Override
    public String toString() {
        return "RegisterUserRequest[username=" + username + ", email=" + email + "]";
    }
}
