package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.InvalidRegistrationException;
import bg.tues.sceneit.service.UserRegistrationService;
import bg.tues.sceneit.service.UsernameTakenException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class UserControllerTest {

    private static final String USERS_URL = "/api/users";
    private static final String CURRENT_USER_URL = "/api/users/me";
    private static final long USER_ID = 1L;
    private static final String USERNAME = "deyan";
    private static final String EMAIL = "deyan@example.com";
    private static final String PASSWORD = "secret123";
    private static final String PASSWORD_HASH = "stored-hash";
    private static final Instant CREATED_AT = Instant.parse("2026-12-21T10:00:00Z");
    private static final String VALID_BODY = """
            {"username": "deyan", "email": "deyan@example.com", "password": "secret123"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRegistrationService registrationService;

    @Test
    void registerReturnsCreatedUserWithoutPasswordHash() throws Exception {
        when(registrationService.register(USERNAME, EMAIL, PASSWORD))
                .thenReturn(new User(USER_ID, USERNAME, EMAIL, PASSWORD_HASH, CREATED_AT));

        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(USER_ID))
                .andExpect(jsonPath("$.username").value(USERNAME))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.createdAt").value(CREATED_AT.toString()))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registerReturnsBadRequestWhenFieldIsBlank() throws Exception {
        String body = """
                {"username": "", "email": "deyan@example.com", "password": "secret123"}
                """;

        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Username is required"));
        verifyNoInteractions(registrationService);
    }

    @Test
    void registerReturnsBadRequestWhenServiceRejectsData() throws Exception {
        when(registrationService.register(any(), any(), any()))
                .thenThrow(new InvalidRegistrationException("Email address is not valid"));

        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Email address is not valid"));
    }

    @Test
    void registerReturnsBadRequestWhenBodyIsNotJson() throws Exception {
        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void registerReturnsConflictWhenDatabaseRejectsSimultaneousDuplicate() throws Exception {
        when(registrationService.register(any(), any(), any()))
                .thenThrow(new DuplicateKeyException("uq_users_username_lower"));

        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("This already exists"));
    }

    @Test
    void registerReturnsConflictWhenUsernameIsTaken() throws Exception {
        when(registrationService.register(any(), any(), any()))
                .thenThrow(new UsernameTakenException(USERNAME));

        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString(USERNAME)));
    }

    @Test
    void currentUserReturnsLoggedInUserWithoutPasswordHash() throws Exception {
        AuthenticatedUser loggedIn = new AuthenticatedUser(new User(USER_ID, USERNAME, EMAIL, PASSWORD_HASH, CREATED_AT));

        mockMvc.perform(get(CURRENT_USER_URL).with(user(loggedIn)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(USER_ID))
                .andExpect(jsonPath("$.username").value(USERNAME))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void currentUserReturnsUnauthorizedWithoutLogin() throws Exception {
        mockMvc.perform(get(CURRENT_USER_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("You need to log in first"));
    }
}
