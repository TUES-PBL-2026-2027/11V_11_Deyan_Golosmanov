package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.Comment;
import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.support.InMemoryCommentRepository;
import bg.tues.sceneit.support.InMemoryFeedRepository;
import bg.tues.sceneit.support.SocialFixture;
import bg.tues.sceneit.support.TestMedia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeedServiceTest {

    private static final Media INCEPTION = TestMedia.movie(1, "Inception");
    private static final Media DUNE = TestMedia.movie(2, "Dune");

    private SocialFixture social;
    private InMemoryCommentRepository comments;
    private FeedService service;
    private UserProfile deyan;
    private UserProfile ivan;
    private UserProfile stranger;

    @BeforeEach
    void setUp() {
        social = new SocialFixture();
        comments = new InMemoryCommentRepository();
        service = new FeedService(new InMemoryFeedRepository(social.logs, comments), social.friendshipService);
        deyan = social.addUser("deyan");
        ivan = social.addUser("ivan");
        stranger = social.addUser("stranger");
        social.befriend(deyan, ivan);
    }

    @Test
    void feedShowsFriendsLogsNewestFirst() {
        WatchLog older = social.watched(ivan, INCEPTION, 9);
        WatchLog newer = social.watched(ivan, DUNE, 7);

        assertThat(service.findFeed(deyan.id(), 0)).extracting(entry -> entry.log().id())
                .containsExactly(newer.id(), older.id());
    }

    @Test
    void feedLeavesOutStrangersPendingRequestsAndOwnLogs() {
        social.askWithoutAnswer(stranger, deyan);
        social.watched(stranger, INCEPTION, 9);
        social.watched(deyan, DUNE, 8);

        assertThat(service.findFeed(deyan.id(), 0)).isEmpty();
    }

    @Test
    void feedLeavesOutWatchlistEntries() {
        social.wantsToWatch(ivan, INCEPTION);

        assertThat(service.findFeed(deyan.id(), 0)).isEmpty();
    }

    @Test
    void feedCountsComments() {
        WatchLog log = social.watched(ivan, INCEPTION, 9);
        comments.save(Comment.unsaved(log.id(), deyan, "Same!", SocialFixture.NOW));

        assertThat(service.findFeed(deyan.id(), 0)).extracting(FeedEntry::commentCount).containsExactly(1);
    }

    @Test
    void feedIsSplitIntoPages() {
        for (int tmdbId = 1; tmdbId <= FeedService.PAGE_SIZE + 1; tmdbId++) {
            social.watched(ivan, TestMedia.movie(tmdbId, "Movie " + tmdbId), null);
        }

        assertThat(service.findFeed(deyan.id(), 0)).hasSize(FeedService.PAGE_SIZE);
        assertThat(service.findFeed(deyan.id(), 1)).hasSize(1);
        assertThat(service.findFeed(deyan.id(), 2)).isEmpty();
    }

    @Test
    void negativePageIsRejected() {
        assertThatThrownBy(() -> service.findFeed(deyan.id(), -1)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void friendHistoryShowsOnlyThatFriendsWatchedLogs() {
        UserProfile maria = social.addUser("maria");
        social.befriend(maria, deyan);
        social.watched(maria, INCEPTION, 5);
        social.wantsToWatch(ivan, DUNE);
        WatchLog ivansLog = social.watched(ivan, INCEPTION, 9);

        assertThat(service.findFriendHistory(deyan.id(), "ivan", 0)).extracting(entry -> entry.log().id())
                .containsExactly(ivansLog.id());
    }

    @Test
    void friendHistoryIgnoresUpperAndLowerCaseOfUsername() {
        social.watched(ivan, INCEPTION, 9);

        assertThat(service.findFriendHistory(deyan.id(), "IVAN", 0)).hasSize(1);
    }

    @Test
    void historyOfStrangerOrUnknownUserIsNotFound() {
        social.watched(stranger, INCEPTION, 9);

        assertThatThrownBy(() -> service.findFriendHistory(deyan.id(), "stranger", 0))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.findFriendHistory(deyan.id(), "nobody", 0))
                .isInstanceOf(NotFoundException.class);
    }
}
