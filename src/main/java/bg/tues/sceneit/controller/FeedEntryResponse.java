package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.FeedEntry;

/**
 * A friend's watch log with the number of comments on it.
 */
public record FeedEntryResponse(String username, WatchLogResponse log, int commentCount) {

    public static FeedEntryResponse from(FeedEntry entry) {
        return new FeedEntryResponse(
                entry.author().username(), WatchLogResponse.from(entry.log()), entry.commentCount());
    }
}
