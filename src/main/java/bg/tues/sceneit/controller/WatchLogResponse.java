package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;

import java.time.Instant;
import java.time.LocalDate;

public record WatchLogResponse(long id,
                               MediaSummaryResponse media,
                               String length,
                               WatchStatus status,
                               Integer rating,
                               LocalDate watchedAt,
                               String comment,
                               Instant createdAt,
                               Instant updatedAt) {

    public static WatchLogResponse from(WatchLog log) {
        WatchEntry entry = log.entry();
        return new WatchLogResponse(
                log.id(),
                MediaSummaryResponse.from(log.media()),
                log.media().describeLength(),
                entry.status(),
                entry.rating() == null ? null : entry.rating().value(),
                entry.watchedAt(),
                entry.comment(),
                log.createdAt(),
                log.updatedAt());
    }
}
