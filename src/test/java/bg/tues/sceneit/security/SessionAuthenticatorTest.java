package bg.tues.sceneit.security;

import bg.tues.sceneit.domain.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionAuthenticatorTest {

    private static final String PASSWORD = "secret123";
    private static final AuthenticatedUser DEYAN = new AuthenticatedUser(
            new User(1L, "deyan", "deyan@example.com", "stored-hash", Instant.parse("2026-12-21T10:00:00Z")));
    private static final AuthenticationManager ACCEPTS_ONLY_THE_PASSWORD = attempt -> {
        if (!PASSWORD.equals(attempt.getCredentials())) {
            throw new BadCredentialsException("Bad credentials");
        }
        return UsernamePasswordAuthenticationToken.authenticated(DEYAN, null, DEYAN.getAuthorities());
    };

    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
    private final SessionAuthenticator authenticator =
            new SessionAuthenticator(ACCEPTS_ONLY_THE_PASSWORD, contextRepository);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void clearLogin() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginIsRememberedForTheNextRequestOfTheSession() {
        authenticator.login("deyan", PASSWORD, request, response);

        MockHttpServletRequest nextRequest = new MockHttpServletRequest();
        nextRequest.setSession(request.getSession(false));
        assertThat(contextRepository.loadDeferredContext(nextRequest).get().getAuthentication().getPrincipal())
                .isEqualTo(DEYAN);
    }

    @Test
    void loginRenewsAnExistingSessionId() {
        String idBeforeLogin = request.getSession().getId();

        authenticator.login("deyan", PASSWORD, request, response);

        assertThat(request.getSession(false).getId()).isNotEqualTo(idBeforeLogin);
    }

    @Test
    void failedLoginSavesNothing() {
        assertThatThrownBy(() -> authenticator.login("deyan", "wrong", request, response))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(contextRepository.containsContext(request)).isFalse();
    }
}
