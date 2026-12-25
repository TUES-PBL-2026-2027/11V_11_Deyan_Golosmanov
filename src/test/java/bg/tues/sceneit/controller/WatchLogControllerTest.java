package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.JsonAuthenticationEntryPoint;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.NotFoundException;
import bg.tues.sceneit.service.WatchLogService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WatchLogController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class WatchLogControllerTest {

    private static final String LOGS_URL = "/api/logs";
    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final AuthenticatedUser DEYAN =
            new AuthenticatedUser(new User(1L, "deyan", "deyan@example.com", "stored-hash", NOW));
    private static final Media INCEPTION =
            new Movie(3L, 27205, new MediaInfo("Inception", 2010, null, List.of(), null), 148);
    private static final WatchEntry ENTRY =
            new WatchEntry(WatchStatus.WATCHED, new Rating(9), LocalDate.of(2026, 12, 24), "Great");
    private static final WatchLog LOG = new WatchLog(5L, 1L, INCEPTION, ENTRY, NOW, NOW);
    private static final String LOG_BODY = """
            {"tmdbId": 27205, "type": "MOVIE", "status": "WATCHED", "rating": 9,
             "watchedAt": "2026-12-24", "comment": "Great"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WatchLogService watchLogService;

    @Test
    void logTitleReturnsSavedLogOfCurrentUser() throws Exception {
        when(watchLogService.logTitle(1L, new MediaKey(27205, MediaType.MOVIE), ENTRY)).thenReturn(LOG);

        mockMvc.perform(post(LOGS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON).content(LOG_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.media.title").value("Inception"))
                .andExpect(jsonPath("$.length").value("2h 28m"))
                .andExpect(jsonPath("$.status").value("WATCHED"))
                .andExpect(jsonPath("$.rating").value(9))
                .andExpect(jsonPath("$.watchedAt").value("2026-12-24"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "11", "9.5", "\"great\""})
    void logTitleRejectsInvalidRating(String rating) throws Exception {
        String body = """
                {"tmdbId": 27205, "type": "MOVIE", "status": "WATCHED", "rating": %s}
                """.formatted(rating);

        mockMvc.perform(post(LOGS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        verifyNoInteractions(watchLogService);
    }

    @Test
    void logTitleRejectsRatingOnWatchlist() throws Exception {
        String body = """
                {"tmdbId": 27205, "type": "MOVIE", "status": "WATCHLIST", "rating": 8}
                """;

        mockMvc.perform(post(LOGS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("A watchlist entry cannot have a rating or a watched date"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"type\": \"MOVIE\", \"status\": \"WATCHED\"}",
            "{\"tmdbId\": 1, \"status\": \"WATCHED\"}",
            "{\"tmdbId\": 1, \"type\": \"MOVIE\"}",
            "{\"tmdbId\": -1, \"type\": \"MOVIE\", \"status\": \"WATCHED\"}",
            "{\"tmdbId\": 1, \"type\": \"MOVIE\", \"status\": \"SEEN\"}"})
    void logTitleRejectsMissingOrInvalidFields(String body) throws Exception {
        mockMvc.perform(post(LOGS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        verifyNoInteractions(watchLogService);
    }

    @Test
    void logTitleReturnsNotFoundForUnknownTitle() throws Exception {
        when(watchLogService.logTitle(anyLong(), any(), any())).thenThrow(new NotFoundException("Title not found"));

        mockMvc.perform(post(LOGS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON).content(LOG_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Title not found"));
    }

    @Test
    void listReturnsOwnLogs() throws Exception {
        when(watchLogService.findOwnLogs(1L)).thenReturn(List.of(LOG));

        mockMvc.perform(get(LOGS_URL).with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5));
    }

    @Test
    void editReturnsChangedLog() throws Exception {
        when(watchLogService.editLog(1L, 5L, ENTRY)).thenReturn(LOG);

        mockMvc.perform(put(LOGS_URL + "/5").with(user(DEYAN)).contentType(APPLICATION_JSON).content("""
                        {"status": "WATCHED", "rating": 9, "watchedAt": "2026-12-24", "comment": "Great"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(9));
    }

    @Test
    void editReturnsNotFoundForSomeoneElsesLog() throws Exception {
        when(watchLogService.editLog(eq(1L), eq(5L), any())).thenThrow(new NotFoundException("Log not found"));

        mockMvc.perform(put(LOGS_URL + "/5").with(user(DEYAN)).contentType(APPLICATION_JSON)
                        .content("{\"status\": \"WATCHED\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete(LOGS_URL + "/5").with(user(DEYAN))).andExpect(status().isNoContent());

        verify(watchLogService).deleteLog(1L, 5L);
    }

    @Test
    void deleteReturnsNotFoundForSomeoneElsesLog() throws Exception {
        doThrow(new NotFoundException("Log not found")).when(watchLogService).deleteLog(1L, 5L);

        mockMvc.perform(delete(LOGS_URL + "/5").with(user(DEYAN))).andExpect(status().isNotFound());
    }

    @Test
    void nonNumericIdIsBadRequest() throws Exception {
        mockMvc.perform(delete(LOGS_URL + "/abc").with(user(DEYAN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid value for: id"));
    }

    @Test
    void everyEndpointNeedsLogin() throws Exception {
        mockMvc.perform(post(LOGS_URL).contentType(APPLICATION_JSON).content(LOG_BODY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(LOGS_URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(LOGS_URL + "/5").contentType(APPLICATION_JSON).content(LOG_BODY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete(LOGS_URL + "/5")).andExpect(status().isUnauthorized());
        verifyNoInteractions(watchLogService);
    }
}
