package bg.tues.sceneit.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * A comment on a watch log.
 *
 * @param id database id, or {@code null} for a comment that has not been saved yet
 */
public record Comment(Long id, long watchLogId, UserProfile author, String text, Instant createdAt) {

    public static final int TEXT_MAX_LENGTH = 1000;

    public Comment {
        Objects.requireNonNull(author, "author");
        Objects.requireNonNull(createdAt, "createdAt");
        if (text == null || text.isBlank()) {
            throw new DomainRuleException("Comment cannot be empty");
        }
        text = text.strip();
        if (text.length() > TEXT_MAX_LENGTH) {
            throw new DomainRuleException("Comment must be at most " + TEXT_MAX_LENGTH + " characters");
        }
    }

    public static Comment unsaved(long watchLogId, UserProfile author, String text, Instant now) {
        return new Comment(null, watchLogId, author, text, now);
    }
}
