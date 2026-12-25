package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Comment;

import java.time.Instant;

public record CommentResponse(long id, String author, String text, Instant createdAt) {

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment.id(), comment.author().username(), comment.text(), comment.createdAt());
    }
}
