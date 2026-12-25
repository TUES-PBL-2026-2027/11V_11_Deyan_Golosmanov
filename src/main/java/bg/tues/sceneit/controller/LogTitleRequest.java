package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Body for logging a title found through the search.
 */
public record LogTitleRequest(
        @NotNull(message = "TMDB id is required") Integer tmdbId,
        @NotNull(message = "Type is required") MediaType type,
        @NotNull(message = "Status is required") WatchStatus status,
        Integer rating,
        LocalDate watchedAt,
        String comment) {

    MediaKey toKey() {
        return new MediaKey(tmdbId, type);
    }

    WatchEntry toEntry() {
        return new WatchEntryRequest(status, rating, watchedAt, comment).toEntry();
    }
}
