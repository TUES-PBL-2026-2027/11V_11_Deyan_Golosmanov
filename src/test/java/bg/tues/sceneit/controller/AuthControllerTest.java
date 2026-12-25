package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.security.SessionAuthenticator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class AuthControllerTest {

    private static final String LOGIN_URL = "/api/auth/login";
    private static final String LOGOUT_URL = "/api/auth/logout";
    private static final String USERNAME = "deyan";
    private static final String PASSWORD = "secret123";
    private static final String LOGIN_BODY = """
            {"username": "deyan", "password": "secret123"}
            """;
    private static final AuthenticatedUser DEYAN = new AuthenticatedUser(
            new User(1L, USERNAME, "deyan@example.com", "stored-hash", Instant.parse("2026-12-21T10:00:00Z")));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SessionAuthenticator sessionAuthenticator;

    @Test
    void loginReturnsUserWithoutPasswordHash() throws Exception {
        when(sessionAuthenticator.login(eq(USERNAME), eq(PASSWORD), any(), any())).thenReturn(DEYAN);

        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(USERNAME))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginReturnsUnauthorizedForWrongCredentials() throws Exception {
        when(sessionAuthenticator.login(any(), any(), any(), any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid username or password"));
    }

    @Test
    void loginReportsServerErrorInsteadOfWrongPasswordWhenStorageFails() throws Exception {
        when(sessionAuthenticator.login(any(), any(), any(), any()))
                .thenThrow(new InternalAuthenticationServiceException("connection lost"));

        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Something went wrong on our side"));
    }

    @Test
    void wrongMethodAndUnknownPathUseTheSameErrorFormat() throws Exception {
        mockMvc.perform(put(LOGIN_URL).with(user(DEYAN)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error").value("Method Not Allowed"));
        mockMvc.perform(get("/api/unknown").with(user(DEYAN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void loginReturnsBadRequestWhenPasswordIsBlank() throws Exception {
        String body = """
                {"username": "deyan", "password": ""}
                """;

        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Password is required"));
        verifyNoInteractions(sessionAuthenticator);
    }

    @Test
    void logoutReturnsNoContent() throws Exception {
        mockMvc.perform(post(LOGOUT_URL).with(user(DEYAN)))
                .andExpect(status().isNoContent());
    }
}
