package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.Comment;
import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.support.InMemoryCommentRepository;
import bg.tues.sceneit.support.SocialFixture;
import bg.tues.sceneit.support.TestMedia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommentServiceTest {

    private static final Media INCEPTION = TestMedia.movie(1, "Inception");
    private static final Media DUNE = TestMedia.movie(2, "Dune");
    private static final long MISSING_ID = 99;

    private SocialFixture social;
    private CommentService service;
    private UserProfile owner;
    private UserProfile friend;
    private UserProfile stranger;
    private WatchLog log;

    @BeforeEach
    void setUp() {
        social = new SocialFixture();
        service = new CommentService(
                new InMemoryCommentRepository(), social.logs, social.friendshipService, SocialFixture.CLOCK);
        owner = social.addUser("owner");
        friend = social.addUser("friend");
        stranger = social.addUser("stranger");
        social.befriend(owner, friend);
        log = social.watched(owner, INCEPTION, 9);
    }

    @Test
    void ownerAndFriendCanWriteAndReadComments() {
        service.addComment(friend, log.id(), "Loved it too");
        service.addComment(owner, log.id(), "Right?");

        assertThat(service.findComments(owner.id(), log.id())).extracting(Comment::text)
                .containsExactly("Loved it too", "Right?");
        assertThat(service.findComments(friend.id(), log.id())).extracting(Comment::author)
                .containsExactly(friend, owner);
    }

    @Test
    void strangerCanNeitherReadNorWriteComments() {
        assertThatThrownBy(() -> service.addComment(stranger, log.id(), "Hi")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.findComments(stranger.id(), log.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void pendingRequestDoesNotGiveAccess() {
        social.askWithoutAnswer(stranger, owner);

        assertThatThrownBy(() -> service.findComments(stranger.id(), log.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void friendCannotReachWatchlistEntryButOwnerCan() {
        WatchLog planned = social.wantsToWatch(owner, DUNE);

        assertThatThrownBy(() -> service.findComments(friend.id(), planned.id()))
                .isInstanceOf(NotFoundException.class);
        assertThat(service.findComments(owner.id(), planned.id())).isEmpty();
    }

    @Test
    void commentOnMissingLogIsNotFound() {
        assertThatThrownBy(() -> service.addComment(owner, MISSING_ID, "Hi")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void blankCommentIsRejected() {
        assertThatThrownBy(() -> service.addComment(friend, log.id(), " ")).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void authorCanDeleteOwnCommentEvenAfterFriendshipEnds() {
        Comment comment = service.addComment(friend, log.id(), "Loved it too");
        social.friendshipService.removeFriend(owner.id(), friend.username());

        service.deleteComment(friend.id(), comment.id());

        assertThat(service.findComments(owner.id(), log.id())).isEmpty();
    }

    @Test
    void someoneElsesCommentCannotBeDeleted() {
        Comment comment = service.addComment(friend, log.id(), "Loved it too");

        assertThatThrownBy(() -> service.deleteComment(owner.id(), comment.id()))
                .isInstanceOf(NotFoundException.class);
        assertThat(service.findComments(owner.id(), log.id())).containsExactly(comment);
    }

    @Test
    void deletingMissingCommentIsNotFound() {
        assertThatThrownBy(() -> service.deleteComment(owner.id(), MISSING_ID)).isInstanceOf(NotFoundException.class);
    }
}
