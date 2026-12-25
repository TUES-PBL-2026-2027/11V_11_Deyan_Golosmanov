package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Body for editing a log. It replaces the whole entry, so a field that is left out is cleared.
 */
public record WatchEntryRequest(
        @NotNull(message = "Status is required") WatchStatus status,
        Integer rating,
        LocalDate watchedAt,
        String comment) {

    WatchEntry toEntry() {
        return new WatchEntry(status, rating == null ? null : new Rating(rating), watchedAt, comment);
    }
}
