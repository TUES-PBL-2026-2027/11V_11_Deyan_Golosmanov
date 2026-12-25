package bg.tues.sceneit.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FriendshipTest {

    private static final Instant ASKED_AT = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant ANSWERED_AT = Instant.parse("2026-12-21T10:00:00Z");
    private static final UserProfile DEYAN = new UserProfile(1, "deyan");
    private static final UserProfile IVAN = new UserProfile(2, "ivan");

    @Test
    void newRequestIsPendingWithoutAnswerTime() {
        Friendship request = Friendship.request(DEYAN, IVAN, ASKED_AT);

        assertThat(request.status()).isEqualTo(FriendshipStatus.PENDING);
        assertThat(request.respondedAt()).isNull();
    }

    @Test
    void requestToYourselfIsRejected() {
        assertThatThrownBy(() -> Friendship.request(DEYAN, DEYAN, ASKED_AT)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void acceptSetsStatusAndAnswerTime() {
        Friendship accepted = Friendship.request(DEYAN, IVAN, ASKED_AT).accept(ANSWERED_AT);

        assertThat(accepted.status()).isEqualTo(FriendshipStatus.ACCEPTED);
        assertThat(accepted.respondedAt()).isEqualTo(ANSWERED_AT);
    }

    @Test
    void answeredRequestCannotBeAnsweredAgain() {
        Friendship declined = Friendship.request(DEYAN, IVAN, ASKED_AT).decline(ANSWERED_AT);

        assertThatThrownBy(() -> declined.accept(ANSWERED_AT)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void requestAgainKeepsIdAndSwapsDirection() {
        Friendship declined = new Friendship(5L, DEYAN, IVAN, FriendshipStatus.DECLINED, ASKED_AT, ANSWERED_AT);

        Friendship again = declined.requestAgain(IVAN, DEYAN, ANSWERED_AT);

        assertThat(again).isEqualTo(
                new Friendship(5L, IVAN, DEYAN, FriendshipStatus.PENDING, ANSWERED_AT, null));
    }

    @Test
    void onlyDeclinedRequestCanBeSentAgain() {
        Friendship pending = Friendship.request(DEYAN, IVAN, ASKED_AT);

        assertThatThrownBy(() -> pending.requestAgain(IVAN, DEYAN, ANSWERED_AT))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void pendingRequestCannotHaveAnswerTime() {
        assertThatThrownBy(() ->
                new Friendship(1L, DEYAN, IVAN, FriendshipStatus.PENDING, ASKED_AT, ANSWERED_AT))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void friendOfReturnsTheOtherSide() {
        Friendship friendship = Friendship.request(DEYAN, IVAN, ASKED_AT);

        assertThat(friendship.friendOf(DEYAN.id())).isEqualTo(IVAN);
        assertThat(friendship.friendOf(IVAN.id())).isEqualTo(DEYAN);
    }
}
