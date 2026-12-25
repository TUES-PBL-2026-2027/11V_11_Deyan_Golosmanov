package bg.tues.sceneit.domain;

import java.time.LocalDate;

/**
 * The part of a watch log that the user fills in.
 *
 * @param status    watched, or saved for later
 * @param rating    {@code null} if not rated; never set for a watchlist entry
 * @param watchedAt {@code null} if unknown; never set for a watchlist entry
 * @param comment   {@code null} if there is none; a blank comment counts as none
 */
public record WatchEntry(WatchStatus status, Rating rating, LocalDate watchedAt, String comment) {

    public static final int COMMENT_MAX_LENGTH = 1000;

    public WatchEntry {
        if (status == null) {
            throw new DomainRuleException("Status is required");
        }
        if (status == WatchStatus.WATCHLIST && (rating != null || watchedAt != null)) {
            throw new DomainRuleException("A watchlist entry cannot have a rating or a watched date");
        }
        comment = comment == null || comment.isBlank() ? null : comment.strip();
        if (comment != null && comment.length() > COMMENT_MAX_LENGTH) {
            throw new DomainRuleException("Comment must be at most " + COMMENT_MAX_LENGTH + " characters");
        }
    }
}
