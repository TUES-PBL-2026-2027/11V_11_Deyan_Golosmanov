package bg.tues.sceneit.domain;

import java.util.Objects;

/**
 * A watch log as a friend sees it.
 */
public record FeedEntry(UserProfile author, WatchLog log, int commentCount) {

    public FeedEntry {
        Objects.requireNonNull(author, "author");
        Objects.requireNonNull(log, "log");
    }
}
