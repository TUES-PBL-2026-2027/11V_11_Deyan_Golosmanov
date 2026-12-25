package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Comment;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.security.JsonAuthenticationEntryPoint;
import bg.tues.sceneit.security.SecurityConfig;
import bg.tues.sceneit.service.CommentService;
import bg.tues.sceneit.service.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommentController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
class CommentControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final AuthenticatedUser DEYAN =
            new AuthenticatedUser(new User(1L, "deyan", "deyan@example.com", "stored-hash", NOW));
    private static final String COMMENTS_URL = "/api/logs/5/comments";
    private static final String BODY = "{\"text\": \"Same!\"}";
    private static final UserProfile AUTHOR = new UserProfile(1, "deyan");
    private static final Comment COMMENT = new Comment(7L, 5, AUTHOR, "Same!", NOW);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentService service;

    @Test
    void addCommentReturnsCreatedCommentOfCurrentUser() throws Exception {
        when(service.addComment(AUTHOR, 5, "Same!")).thenReturn(COMMENT);

        mockMvc.perform(post(COMMENTS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.author").value("deyan"))
                .andExpect(jsonPath("$.text").value("Same!"));
    }

    @Test
    void addCommentRejectsBlankText() throws Exception {
        mockMvc.perform(post(COMMENTS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON)
                        .content("{\"text\": \"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Comment cannot be empty"));
        verifyNoInteractions(service);
    }

    @Test
    void addCommentRejectsZeroCharacterThatTheDatabaseCannotStore() throws Exception {
        mockMvc.perform(post(COMMENTS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON)
                        .content("{\"text\": \"a\\u0000b\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void addCommentReturnsNotFoundForHiddenLog() throws Exception {
        when(service.addComment(AUTHOR, 5, "Same!")).thenThrow(new NotFoundException("Log not found"));

        mockMvc.perform(post(COMMENTS_URL).with(user(DEYAN)).contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void listReturnsComments() throws Exception {
        when(service.findComments(1, 5)).thenReturn(List.of(COMMENT));

        mockMvc.perform(get(COMMENTS_URL).with(user(DEYAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].text").value("Same!"));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/comments/7").with(user(DEYAN))).andExpect(status().isNoContent());

        verify(service).deleteComment(1, 7);
    }

    @Test
    void deleteReturnsNotFoundForSomeoneElsesComment() throws Exception {
        doThrow(new NotFoundException("Comment not found")).when(service).deleteComment(1, 7);

        mockMvc.perform(delete("/api/comments/7").with(user(DEYAN))).andExpect(status().isNotFound());
    }

    @Test
    void everyEndpointNeedsLogin() throws Exception {
        mockMvc.perform(get(COMMENTS_URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(COMMENTS_URL).contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/comments/7")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
