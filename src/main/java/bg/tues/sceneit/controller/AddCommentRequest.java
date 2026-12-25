package bg.tues.sceneit.controller;

import jakarta.validation.constraints.NotBlank;

public record AddCommentRequest(@NotBlank(message = "Comment cannot be empty") String text) {
}
