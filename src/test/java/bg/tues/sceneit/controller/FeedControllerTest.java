package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.JsonAuthenticationEntryPoint;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.FeedService;
import bg.tues.sceneit.service.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FeedController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class FeedControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final AuthenticatedUser DEYAN =
            new AuthenticatedUser(new User(1L, "deyan", "deyan@example.com", "stored-hash", NOW));
    private static final FeedEntry ENTRY = new FeedEntry(
            new UserProfile(2, "ivan"),
            new WatchLog(5L, 2, new Movie(3L, 27205, new MediaInfo("Inception", 2010, null, List.of(), null), 148),
                    new WatchEntry(WatchStatus.WATCHED, new Rating(9), null, "Great"), NOW, NOW),
            4);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FeedService service;

    @Test
    void feedReturnsFirstPageByDefault() throws Exception {
        when(service.findFeed(1, 0)).thenReturn(List.of(ENTRY));

        mockMvc.perform(get("/api/feed").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("ivan"))
                .andExpect(jsonPath("$[0].commentCount").value(4))
                .andExpect(jsonPath("$[0].log.id").value(5))
                .andExpect(jsonPath("$[0].log.media.title").value("Inception"))
                .andExpect(jsonPath("$[0].log.rating").value(9));
    }

    @Test
    void feedPassesRequestedPage() throws Exception {
        when(service.findFeed(1, 3)).thenReturn(List.of(ENTRY));

        mockMvc.perform(get("/api/feed").param("page", "3").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].log.id").value(5));
    }

    @Test
    void feedRejectsInvalidPage() throws Exception {
        when(service.findFeed(1, -1)).thenThrow(new DomainRuleException("Page cannot be negative"));

        mockMvc.perform(get("/api/feed").param("page", "-1").with(user(DEYAN))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/feed").param("page", "two").with(user(DEYAN))).andExpect(status().isBadRequest());
    }

    @Test
    void friendHistoryReturnsFriendsLogs() throws Exception {
        when(service.findFriendHistory(1, "ivan", 0)).thenReturn(List.of(ENTRY));

        mockMvc.perform(get("/api/friends/ivan/logs").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].log.media.title").value("Inception"));
    }

    @Test
    void friendHistoryReturnsNotFoundForStranger() throws Exception {
        when(service.findFriendHistory(1, "maria", 0)).thenThrow(new NotFoundException("Friend not found"));

        mockMvc.perform(get("/api/friends/maria/logs").with(user(DEYAN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Friend not found"));
    }

    @Test
    void everyEndpointNeedsLogin() throws Exception {
        mockMvc.perform(get("/api/feed")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/friends/ivan/logs")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
