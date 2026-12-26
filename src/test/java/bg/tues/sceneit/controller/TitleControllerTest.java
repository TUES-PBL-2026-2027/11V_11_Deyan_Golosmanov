package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.TitleDetails;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.NotFoundException;
import bg.tues.sceneit.service.TitleOverview;
import bg.tues.sceneit.service.TitleService;
import bg.tues.sceneit.support.TestMedia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TitleController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class TitleControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final AuthenticatedUser DEYAN =
            new AuthenticatedUser(new User(1L, "deyan", "deyan@example.com", "stored-hash", NOW));
    private static final MediaKey INCEPTION = new MediaKey(27205, MediaType.MOVIE);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private TitleService service;

    @Test
    void titleIsReturnedWithFriendsLogs() throws Exception {
        Media media = TestMedia.movie(27205, "Inception", new PublicRating(8.4, 41000));
        WatchLog log = new WatchLog(5L, 2, media,
                new WatchEntry(WatchStatus.WATCHED, new Rating(9), null, "Great"), NOW, NOW);
        when(service.findTitle(1, INCEPTION)).thenReturn(new TitleOverview(
                new TitleDetails(media, "Dreams.", "https://images.test/wide.jpg"), null,
                List.of(new FeedEntry(new UserProfile(2, "ivan"), log, 4))));

        mockMvc.perform(get("/api/titles/MOVIE/27205").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.media.title").value("Inception"))
                .andExpect(jsonPath("$.length").value("2h 28m"))
                .andExpect(jsonPath("$.overview").value("Dreams."))
                .andExpect(jsonPath("$.backdropUrl").value("https://images.test/wide.jpg"))
                .andExpect(jsonPath("$.publicRating").value(8.4))
                .andExpect(jsonPath("$.ownLog").value(nullValue()))
                .andExpect(jsonPath("$.friendLogs[0].username").value("ivan"))
                .andExpect(jsonPath("$.friendLogs[0].log.rating").value(9));
    }

    @Test
    void publicRatingWithoutVotesIsLeftEmpty() throws Exception {
        Media media = TestMedia.movie(27205, "Inception", new PublicRating(0, 0));
        when(service.findTitle(1, INCEPTION))
                .thenReturn(new TitleOverview(new TitleDetails(media, null, null), null, List.of()));

        mockMvc.perform(get("/api/titles/MOVIE/27205").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicRating").value(nullValue()));
    }

    @Test
    void unknownTitleIsNotFound() throws Exception {
        when(service.findTitle(1, INCEPTION)).thenThrow(new NotFoundException("Title not found"));

        mockMvc.perform(get("/api/titles/MOVIE/27205").with(user(DEYAN))).andExpect(status().isNotFound());
    }

    @Test
    void impossibleTypeOrNumberIsRejected() throws Exception {
        mockMvc.perform(get("/api/titles/BOOK/27205").with(user(DEYAN))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/titles/MOVIE/first").with(user(DEYAN))).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/titles/MOVIE/0").with(user(DEYAN))).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void titleNeedsLogin() throws Exception {
        mockMvc.perform(get("/api/titles/MOVIE/27205")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
