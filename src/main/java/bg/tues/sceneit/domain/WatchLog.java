package bg.tues.sceneit.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * One title in one user's history. Its owner and title never change; the entry changes only through
 * {@link #changeEntry(WatchEntry)}, and {@link WatchEntry} guarantees that the new state is valid.
 */
public class WatchLog {

    private final Long id;
    private final long userId;
    private final Media media;
    private final Instant createdAt;
    private final Instant updatedAt;
    private WatchEntry entry;

    /**
     * Restores a saved log.
     */
    public WatchLog(Long id, long userId, Media media, WatchEntry entry, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.userId = userId;
        this.media = Objects.requireNonNull(media, "media");
        this.entry = Objects.requireNonNull(entry, "entry");
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Creates a log that is not saved yet, so the storage assigns its id and timestamps.
     */
    public static WatchLog unsaved(long userId, Media media, WatchEntry entry) {
        return new WatchLog(null, userId, media, entry, null, null);
    }

    public void changeEntry(WatchEntry newEntry) {
        this.entry = Objects.requireNonNull(newEntry, "newEntry");
    }

    public boolean isOwnedBy(long otherUserId) {
        return userId == otherUserId;
    }

    public Long id() {
        return id;
    }

    public long userId() {
        return userId;
    }

    public Media media() {
        return media;
    }

    public WatchEntry entry() {
        return entry;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
