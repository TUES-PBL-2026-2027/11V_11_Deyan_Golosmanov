package bg.tues.sceneit.controller;

import bg.tues.sceneit.catalog.CatalogUnavailableException;
import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.JsonAuthenticationEntryPoint;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.InvalidSearchQueryException;
import bg.tues.sceneit.service.MediaSearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class SearchControllerTest {

    private static final String SEARCH_URL = "/api/search";
    private static final AuthenticatedUser DEYAN = new AuthenticatedUser(
            new User(1L, "deyan", "deyan@example.com", "stored-hash", Instant.parse("2026-12-21T10:00:00Z")));
    private static final Media INCEPTION = new Movie(null, 27205, new MediaInfo(
            "Inception", 2010, "https://images.test/inception.jpg", List.of(new Genre(28, "Action")), null), null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MediaSearchService mediaSearchService;

    @Test
    void searchReturnsResultsForLoggedInUser() throws Exception {
        when(mediaSearchService.search("inception")).thenReturn(List.of(INCEPTION));

        mockMvc.perform(get(SEARCH_URL).param("query", "inception").with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tmdbId").value(27205))
                .andExpect(jsonPath("$[0].type").value("MOVIE"))
                .andExpect(jsonPath("$[0].title").value("Inception"))
                .andExpect(jsonPath("$[0].releaseYear").value(2010))
                .andExpect(jsonPath("$[0].genres[0]").value("Action"));
    }

    @Test
    void searchReturnsUnauthorizedWithoutLogin() throws Exception {
        mockMvc.perform(get(SEARCH_URL).param("query", "inception"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(mediaSearchService);
    }

    @Test
    void searchReturnsBadRequestWhenQueryIsMissing() throws Exception {
        mockMvc.perform(get(SEARCH_URL).with(user(DEYAN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Missing request parameter: query"));
    }

    @Test
    void searchReturnsBadRequestWhenServiceRejectsQuery() throws Exception {
        when(mediaSearchService.search(any())).thenThrow(new InvalidSearchQueryException("Search text is too short"));

        mockMvc.perform(get(SEARCH_URL).param("query", "a").with(user(DEYAN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Search text is too short"));
    }

    @Test
    void searchReturnsServiceUnavailableWhenCatalogIsDown() throws Exception {
        when(mediaSearchService.search(any())).thenThrow(new CatalogUnavailableException(new RuntimeException()));

        mockMvc.perform(get(SEARCH_URL).param("query", "inception").with(user(DEYAN)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("The movie catalog is unavailable right now"));
    }
}
