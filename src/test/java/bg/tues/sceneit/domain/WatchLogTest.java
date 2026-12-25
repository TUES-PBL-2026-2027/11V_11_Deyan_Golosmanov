package bg.tues.sceneit.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WatchLogTest {

    private static final LocalDate WATCHED_ON = LocalDate.of(2026, 12, 1);
    private static final long OWNER_ID = 1;
    private static final Media MOVIE =
            new Movie(1L, 27205, new MediaInfo("Inception", 2010, null, List.of(), null), 148);

    @Test
    void watchedEntryKeepsRatingDateAndComment() {
        WatchEntry entry = new WatchEntry(WatchStatus.WATCHED, new Rating(9), WATCHED_ON, " Great ");

        assertThat(entry.rating()).isEqualTo(new Rating(9));
        assertThat(entry.watchedAt()).isEqualTo(WATCHED_ON);
        assertThat(entry.comment()).isEqualTo("Great");
    }

    @Test
    void watchlistEntryRejectsRating() {
        assertThatThrownBy(() -> new WatchEntry(WatchStatus.WATCHLIST, new Rating(9), null, null))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void watchlistEntryRejectsWatchedDate() {
        assertThatThrownBy(() -> new WatchEntry(WatchStatus.WATCHLIST, null, WATCHED_ON, null))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void entryRejectsMissingStatus() {
        assertThatThrownBy(() -> new WatchEntry(null, null, null, null)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void blankCommentCountsAsNoComment() {
        assertThat(new WatchEntry(WatchStatus.WATCHED, null, null, "  ").comment()).isNull();
    }

    @Test
    void entryAcceptsLongestCommentAndRejectsLonger() {
        String longest = "a".repeat(WatchEntry.COMMENT_MAX_LENGTH);

        assertThat(new WatchEntry(WatchStatus.WATCHED, null, null, longest).comment()).isEqualTo(longest);
        assertThatThrownBy(() -> new WatchEntry(WatchStatus.WATCHED, null, null, longest + "a"))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void changeEntryMovesTitleFromWatchlistToWatched() {
        WatchLog log = WatchLog.unsaved(OWNER_ID, MOVIE, new WatchEntry(WatchStatus.WATCHLIST, null, null, null));
        WatchEntry watched = new WatchEntry(WatchStatus.WATCHED, new Rating(8), WATCHED_ON, null);

        log.changeEntry(watched);

        assertThat(log.entry()).isEqualTo(watched);
    }

    @Test
    void logIsOwnedOnlyByItsUser() {
        WatchLog log = WatchLog.unsaved(OWNER_ID, MOVIE, new WatchEntry(WatchStatus.WATCHED, null, null, null));

        assertThat(log.isOwnedBy(OWNER_ID)).isTrue();
        assertThat(log.isOwnedBy(OWNER_ID + 1)).isFalse();
    }
}
