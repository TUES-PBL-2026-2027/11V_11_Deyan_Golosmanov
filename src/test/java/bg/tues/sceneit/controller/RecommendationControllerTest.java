package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.RecommendationService;
import bg.tues.sceneit.service.RecommendedTitle;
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

@WebMvcTest(RecommendationController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class RecommendationControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final AuthenticatedUser DEYAN =
            new AuthenticatedUser(new User(1L, "deyan", "deyan@example.com", "stored-hash", NOW));
    private static final Media DUNE = new Movie(null, 438631, new MediaInfo(
            "Dune", 2021, "https://image.example/dune.jpg", List.of(), new PublicRating(7.8, 13_000)), 155);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecommendationService service;

    @Test
    void recommendationsReturnMediaScoreAndReasons() throws Exception {
        when(service.recommendFor(1)).thenReturn(List.of(new RecommendedTitle(
                DUNE, 0.8, List.of("ivan rated it 9/10", "7.8 on TMDB"))));

        mockMvc.perform(get("/api/recommendations").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].media.tmdbId").value(438631))
                .andExpect(jsonPath("$[0].media.type").value("MOVIE"))
                .andExpect(jsonPath("$[0].media.title").value("Dune"))
                .andExpect(jsonPath("$[0].media.releaseYear").value(2021))
                .andExpect(jsonPath("$[0].media.posterUrl").value("https://image.example/dune.jpg"))
                .andExpect(jsonPath("$[0].score").value(0.8))
                .andExpect(jsonPath("$[0].reasons[0]").value("ivan rated it 9/10"));
    }

    @Test
    void recommendationsNeedLogin() throws Exception {
        mockMvc.perform(get("/api/recommendations")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
