package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Comment;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CommentController {

    private static final String LOG_COMMENTS_URL = "/api/logs/{logId}/comments";

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping(LOG_COMMENTS_URL)
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                      @PathVariable long logId,
                                      @Valid @RequestBody AddCommentRequest request) {
        Comment comment = commentService.addComment(currentUser.user().profile(), logId, request.text());
        return CommentResponse.from(comment);
    }

    @GetMapping(LOG_COMMENTS_URL)
    public List<CommentResponse> findComments(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                              @PathVariable long logId) {
        return commentService.findComments(currentUser.user().id(), logId).stream()
                .map(CommentResponse::from)
                .toList();
    }

    @DeleteMapping("/api/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@AuthenticationPrincipal AuthenticatedUser currentUser, @PathVariable long id) {
        commentService.deleteComment(currentUser.user().id(), id);
    }
}
