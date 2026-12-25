package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.FriendshipStatus;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.JsonAuthenticationEntryPoint;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.ConflictException;
import bg.tues.sceneit.service.FriendshipService;
import bg.tues.sceneit.service.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FriendController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class FriendControllerTest {

    private static final String FRIENDS_URL = "/api/friends";
    private static final String REQUESTS_URL = "/api/friends/requests";
    private static final String INCOMING_URL = "/api/friends/requests/incoming";
    private static final String OUTGOING_URL = "/api/friends/requests/outgoing";
    private static final Instant ASKED_AT = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant ANSWERED_AT = Instant.parse("2026-12-21T10:00:00Z");

    private static final User DEYAN_USER =
            new User(1L, "deyan", "deyan@example.com", "stored-hash", ASKED_AT);
    private static final AuthenticatedUser DEYAN = new AuthenticatedUser(DEYAN_USER);
    private static final UserProfile DEYAN_PROFILE = DEYAN_USER.profile();
    private static final UserProfile IVAN_PROFILE = new UserProfile(2L, "ivan");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FriendshipService friendshipService;

    @Test
    void sendRequestReturnsCreatedWithoutEmail() throws Exception {
        Friendship created = new Friendship(10L, DEYAN_PROFILE, IVAN_PROFILE, FriendshipStatus.PENDING, ASKED_AT, null);
        when(friendshipService.sendRequest(DEYAN_PROFILE, "ivan")).thenReturn(created);

        mockMvc.perform(post(REQUESTS_URL)
                        .with(user(DEYAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "ivan"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.requester").value("deyan"))
                .andExpect(jsonPath("$.addressee").value("ivan"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.createdAt").value(ASKED_AT.toString()))
                .andExpect(jsonPath("$.respondedAt").value(nullValue()))
                .andExpect(content().string(not(containsString("email"))))
                .andExpect(content().string(not(containsString("@"))));
    }

    @Test
    void sendRequestReturnsBadRequestWhenUsernameIsBlank() throws Exception {
        mockMvc.perform(post(REQUESTS_URL)
                        .with(user(DEYAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Username is required"));
        verifyNoInteractions(friendshipService);
    }

    @Test
    void sendRequestReturnsBadRequestWhenBodyIsNotJson() throws Exception {
        mockMvc.perform(post(REQUESTS_URL)
                        .with(user(DEYAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        verifyNoInteractions(friendshipService);
    }

    @Test
    void sendRequestMapsConflictAndNotFoundErrors() throws Exception {
        when(friendshipService.sendRequest(DEYAN_PROFILE, "deyan"))
                .thenThrow(new ConflictException("You cannot send a friend request to yourself"));
        when(friendshipService.sendRequest(DEYAN_PROFILE, "ghost"))
                .thenThrow(new NotFoundException("User 'ghost' was not found"));

        mockMvc.perform(post(REQUESTS_URL)
                        .with(user(DEYAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "deyan"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("You cannot send a friend request to yourself"));

        mockMvc.perform(post(REQUESTS_URL)
                        .with(user(DEYAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "ghost"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User 'ghost' was not found"));
    }

    @Test
    void listIncomingAndOutgoingRequestsReturnUsernamesWithoutEmails() throws Exception {
        Friendship incoming = new Friendship(11L, IVAN_PROFILE, DEYAN_PROFILE, FriendshipStatus.PENDING, ASKED_AT, null);
        Friendship outgoing = new Friendship(12L, DEYAN_PROFILE, IVAN_PROFILE, FriendshipStatus.PENDING, ASKED_AT, null);
        when(friendshipService.listIncomingRequests(DEYAN_PROFILE.id())).thenReturn(List.of(incoming));
        when(friendshipService.listOutgoingRequests(DEYAN_PROFILE.id())).thenReturn(List.of(outgoing));

        mockMvc.perform(get(INCOMING_URL).with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11L))
                .andExpect(jsonPath("$[0].requester").value("ivan"))
                .andExpect(jsonPath("$[0].addressee").value("deyan"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(content().string(not(containsString("email"))))
                .andExpect(content().string(not(containsString("@"))));

        mockMvc.perform(get(OUTGOING_URL).with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(12L))
                .andExpect(jsonPath("$[0].requester").value("deyan"))
                .andExpect(jsonPath("$[0].addressee").value("ivan"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(content().string(not(containsString("email"))))
                .andExpect(content().string(not(containsString("@"))));
    }

    @Test
    void acceptAndDeclineReturnUpdatedRequestWithoutEmail() throws Exception {
        Friendship accepted = new Friendship(
                10L, IVAN_PROFILE, DEYAN_PROFILE, FriendshipStatus.ACCEPTED, ASKED_AT, ANSWERED_AT);
        Friendship declined = new Friendship(
                11L, IVAN_PROFILE, DEYAN_PROFILE, FriendshipStatus.DECLINED, ASKED_AT, ANSWERED_AT);
        when(friendshipService.acceptRequest(DEYAN_PROFILE.id(), 10L)).thenReturn(accepted);
        when(friendshipService.declineRequest(DEYAN_PROFILE.id(), 11L)).thenReturn(declined);

        mockMvc.perform(post(REQUESTS_URL + "/10/accept").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.respondedAt").value(ANSWERED_AT.toString()))
                .andExpect(content().string(not(containsString("email"))))
                .andExpect(content().string(not(containsString("@"))));

        mockMvc.perform(post(REQUESTS_URL + "/11/decline").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11L))
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.respondedAt").value(ANSWERED_AT.toString()))
                .andExpect(content().string(not(containsString("email"))))
                .andExpect(content().string(not(containsString("@"))));
    }

    @Test
    void acceptReturnsNotFoundWhenRequestIsMissingOrNotAllowed() throws Exception {
        when(friendshipService.acceptRequest(DEYAN_PROFILE.id(), 99L))
                .thenThrow(new NotFoundException("Friend request was not found"));

        mockMvc.perform(post(REQUESTS_URL + "/99/accept").with(user(DEYAN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Friend request was not found"));
    }

    @Test
    void listFriendsReturnsUsernamesWithoutEmails() throws Exception {
        when(friendshipService.listFriends(DEYAN_PROFILE.id())).thenReturn(List.of(IVAN_PROFILE));

        mockMvc.perform(get(FRIENDS_URL).with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2L))
                .andExpect(jsonPath("$[0].username").value("ivan"))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(content().string(not(containsString("email"))))
                .andExpect(content().string(not(containsString("@"))));
    }

    @Test
    void removeFriendReturnsNoContent() throws Exception {
        mockMvc.perform(delete(FRIENDS_URL + "/ivan").with(user(DEYAN)))
                .andExpect(status().isNoContent());

        verify(friendshipService).removeFriend(DEYAN_PROFILE.id(), "ivan");
    }

    @Test
    void removeFriendMapsNotFoundAndBadRequestErrors() throws Exception {
        doThrow(new NotFoundException("You are not friends with 'ivan'"))
                .when(friendshipService).removeFriend(DEYAN_PROFILE.id(), "ivan");
        doThrow(new DomainRuleException("Username is required"))
                .when(friendshipService).removeFriend(DEYAN_PROFILE.id(), " ");

        mockMvc.perform(delete(FRIENDS_URL + "/ivan").with(user(DEYAN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("You are not friends with 'ivan'"));

        mockMvc.perform(delete(FRIENDS_URL + "/ ").with(user(DEYAN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Username is required"));
    }

    @Test
    void allFriendEndpointsReturnUnauthorizedWithoutLogin() throws Exception {
        mockMvc.perform(post(REQUESTS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "ivan"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("You need to log in first"));

        mockMvc.perform(get(INCOMING_URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(OUTGOING_URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(REQUESTS_URL + "/10/accept")).andExpect(status().isUnauthorized());
        mockMvc.perform(post(REQUESTS_URL + "/10/decline")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(FRIENDS_URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(FRIENDS_URL + "/ivan")).andExpect(status().isUnauthorized());

        verifyNoInteractions(friendshipService);
    }
}
