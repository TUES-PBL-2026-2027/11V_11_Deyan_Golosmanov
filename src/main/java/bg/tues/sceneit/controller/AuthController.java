package bg.tues.sceneit.controller;

import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.SessionAuthenticator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login endpoint. Logout is handled by Spring Security at POST /api/auth/logout.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SessionAuthenticator sessionAuthenticator;

    public AuthController(SessionAuthenticator sessionAuthenticator) {
        this.sessionAuthenticator = sessionAuthenticator;
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request,
                              HttpServletRequest httpRequest,
                              HttpServletResponse httpResponse) {
        AuthenticatedUser user = sessionAuthenticator.login(
                request.username(), request.password(), httpRequest, httpResponse);
        return UserResponse.from(user.user());
    }
}
