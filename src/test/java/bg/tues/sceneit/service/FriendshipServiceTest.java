package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.FriendshipStatus;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.support.InMemoryFriendshipRepository;
import bg.tues.sceneit.support.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FriendshipServiceTest {

    private static final Instant ASKED_AT = Instant.parse("2026-12-20T10:00:00Z");
    private static final Instant ANSWERED_AT = Instant.parse("2026-12-21T10:00:00Z");
    private static final Instant REASKED_AT = Instant.parse("2026-12-22T10:00:00Z");
    private static final String PASSWORD_HASH = "stored-hash";

    private InMemoryFriendshipRepository friendshipRepository;
    private InMemoryUserRepository userRepository;
    private MutableClock clock;
    private FriendshipService service;

    private UserProfile deyan;
    private UserProfile ivan;
    private UserProfile maria;

    @BeforeEach
    void setUp() {
        friendshipRepository = new InMemoryFriendshipRepository();
        userRepository = new InMemoryUserRepository();
        clock = new MutableClock(ASKED_AT);
        service = new FriendshipService(friendshipRepository, userRepository, clock);

        deyan = saveUser("deyan", "deyan@example.com");
        ivan = saveUser("ivan", "ivan@example.com");
        maria = saveUser("maria", "maria@example.com");
    }

    @Test
    void sendRequestCreatesPendingFriendshipWithoutRespondedAt() {
        Friendship request = service.sendRequest(deyan, "  ivan  ");

        assertThat(request.id()).isNotNull();
        assertThat(request.requester()).isEqualTo(deyan);
        assertThat(request.addressee()).isEqualTo(ivan);
        assertThat(request.status()).isEqualTo(FriendshipStatus.PENDING);
        assertThat(request.createdAt()).isEqualTo(ASKED_AT);
        assertThat(request.respondedAt()).isNull();
    }

    @Test
    void sendRequestRejectsBlankUsername() {
        assertThatThrownBy(() -> service.sendRequest(deyan, "   "))
                .isInstanceOf(DomainRuleException.class);
        assertThatThrownBy(() -> service.sendRequest(deyan, null))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void sendRequestToYourselfThrowsConflictInsteadOfBadRequest() {
        assertThatThrownBy(() -> service.sendRequest(deyan, deyan.username()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void sendRequestToUnknownUsernameThrowsNotFound() {
        assertThatThrownBy(() -> service.sendRequest(deyan, "unknown"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void sendRequestRejectsDuplicatePendingRequestInSameDirection() {
        service.sendRequest(deyan, ivan.username());

        assertThatThrownBy(() -> service.sendRequest(deyan, ivan.username()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void sendRequestRejectsPendingRequestInReverseDirection() {
        service.sendRequest(deyan, ivan.username());

        assertThatThrownBy(() -> service.sendRequest(ivan, deyan.username()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void sendRequestRejectsExistingFriendInEitherDirection() {
        Friendship request = service.sendRequest(deyan, ivan.username());
        clock.setInstant(ANSWERED_AT);
        service.acceptRequest(ivan.id(), request.id());

        assertThatThrownBy(() -> service.sendRequest(deyan, ivan.username()))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> service.sendRequest(ivan, deyan.username()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void sendRequestAfterDeclineInSameDirectionReusesRowAndClearsRespondedAt() {
        Friendship initial = service.sendRequest(deyan, ivan.username());
        clock.setInstant(ANSWERED_AT);
        Friendship declined = service.declineRequest(ivan.id(), initial.id());
        assertThat(declined.respondedAt()).isEqualTo(ANSWERED_AT);

        clock.setInstant(REASKED_AT);
        Friendship again = service.sendRequest(deyan, ivan.username());

        assertThat(again.id()).isEqualTo(initial.id());
        assertThat(again.requester()).isEqualTo(deyan);
        assertThat(again.addressee()).isEqualTo(ivan);
        assertThat(again.status()).isEqualTo(FriendshipStatus.PENDING);
        assertThat(again.createdAt()).isEqualTo(REASKED_AT);
        assertThat(again.respondedAt()).isNull();
    }

    @Test
    void sendRequestAfterDeclineInReverseDirectionReusesRowAndSwapsSides() {
        Friendship initial = service.sendRequest(deyan, ivan.username());
        clock.setInstant(ANSWERED_AT);
        service.declineRequest(ivan.id(), initial.id());

        clock.setInstant(REASKED_AT);
        Friendship again = service.sendRequest(ivan, deyan.username());

        assertThat(again.id()).isEqualTo(initial.id());
        assertThat(again.requester()).isEqualTo(ivan);
        assertThat(again.addressee()).isEqualTo(deyan);
        assertThat(again.status()).isEqualTo(FriendshipStatus.PENDING);
        assertThat(again.createdAt()).isEqualTo(REASKED_AT);
        assertThat(again.respondedAt()).isNull();
    }

    @Test
    void listIncomingAndOutgoingRequestsReturnOnlyMatchingPendingRequests() {
        Friendship outgoing = service.sendRequest(deyan, ivan.username());
        Friendship incoming = service.sendRequest(maria, deyan.username());

        assertThat(service.findOutgoingRequests(deyan.id())).containsExactly(outgoing);
        assertThat(service.findIncomingRequests(deyan.id())).containsExactly(incoming);

        clock.setInstant(ANSWERED_AT);
        service.acceptRequest(deyan.id(), incoming.id());

        assertThat(service.findIncomingRequests(deyan.id())).isEmpty();
        assertThat(service.findOutgoingRequests(deyan.id())).containsExactly(outgoing);
    }

    @Test
    void acceptRequestAllowsAddresseeAndSetsRespondedAt() {
        Friendship pending = service.sendRequest(deyan, ivan.username());
        clock.setInstant(ANSWERED_AT);

        Friendship accepted = service.acceptRequest(ivan.id(), pending.id());

        assertThat(accepted.status()).isEqualTo(FriendshipStatus.ACCEPTED);
        assertThat(accepted.respondedAt()).isEqualTo(ANSWERED_AT);
    }

    @Test
    void declineRequestAllowsAddresseeAndSetsRespondedAt() {
        Friendship pending = service.sendRequest(deyan, ivan.username());
        clock.setInstant(ANSWERED_AT);

        Friendship declined = service.declineRequest(ivan.id(), pending.id());

        assertThat(declined.status()).isEqualTo(FriendshipStatus.DECLINED);
        assertThat(declined.respondedAt()).isEqualTo(ANSWERED_AT);
    }

    @Test
    void requesterCannotAcceptOrDeclineOwnRequest() {
        Friendship pending = service.sendRequest(deyan, ivan.username());

        assertThatThrownBy(() -> service.acceptRequest(deyan.id(), pending.id()))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.declineRequest(deyan.id(), pending.id()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void unrelatedUserCannotAcceptOrDeclineRequest() {
        Friendship pending = service.sendRequest(deyan, ivan.username());

        assertThatThrownBy(() -> service.acceptRequest(maria.id(), pending.id()))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.declineRequest(maria.id(), pending.id()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void answeringUnknownOrAlreadyAnsweredRequestThrowsNotFound() {
        assertThatThrownBy(() -> service.acceptRequest(ivan.id(), 999L))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.declineRequest(ivan.id(), 999L))
                .isInstanceOf(NotFoundException.class);

        Friendship accepted = service.sendRequest(deyan, ivan.username());
        clock.setInstant(ANSWERED_AT);
        service.acceptRequest(ivan.id(), accepted.id());

        assertThatThrownBy(() -> service.acceptRequest(ivan.id(), accepted.id()))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.declineRequest(ivan.id(), accepted.id()))
                .isInstanceOf(NotFoundException.class);

        Friendship declined = service.sendRequest(maria, ivan.username());
        service.declineRequest(ivan.id(), declined.id());

        assertThatThrownBy(() -> service.acceptRequest(ivan.id(), declined.id()))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.declineRequest(ivan.id(), declined.id()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void listFriendsReturnsAcceptedFriendsFromBothDirections() {
        Friendship askedByDeyan = service.sendRequest(deyan, ivan.username());
        Friendship askedByMaria = service.sendRequest(maria, deyan.username());
        clock.setInstant(ANSWERED_AT);
        service.acceptRequest(ivan.id(), askedByDeyan.id());
        service.acceptRequest(deyan.id(), askedByMaria.id());

        assertThat(service.findFriends(deyan.id())).containsExactly(ivan, maria);
        assertThat(service.findFriends(ivan.id())).containsExactly(deyan);
    }

    @Test
    void removeFriendDeletesAcceptedFriendshipFromEitherSide() {
        Friendship friendship = service.sendRequest(deyan, ivan.username());
        clock.setInstant(ANSWERED_AT);
        service.acceptRequest(ivan.id(), friendship.id());

        service.removeFriend(ivan.id(), deyan.username());

        assertThat(service.findFriends(deyan.id())).isEmpty();
        assertThat(service.findFriends(ivan.id())).isEmpty();
        assertThat(friendshipRepository.findBetween(deyan.id(), ivan.id())).isEmpty();
    }

    @Test
    void removeFriendRejectsBlankUsername() {
        assertThatThrownBy(() -> service.removeFriend(deyan.id(), "   "))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void removeFriendRejectsUnknownUserOrNonAcceptedRelationship() {
        assertThatThrownBy(() -> service.removeFriend(deyan.id(), "unknown"))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.removeFriend(deyan.id(), ivan.username()))
                .isInstanceOf(NotFoundException.class);

        Friendship pending = service.sendRequest(deyan, ivan.username());
        assertThatThrownBy(() -> service.removeFriend(deyan.id(), ivan.username()))
                .isInstanceOf(NotFoundException.class);
        assertThat(friendshipRepository.findById(pending.id())).isPresent();

        clock.setInstant(ANSWERED_AT);
        service.declineRequest(ivan.id(), pending.id());
        assertThatThrownBy(() -> service.removeFriend(deyan.id(), ivan.username()))
                .isInstanceOf(NotFoundException.class);
    }

    private UserProfile saveUser(String username, String email) {
        return userRepository.save(User.unsaved(username, email, PASSWORD_HASH, ASKED_AT)).profile();
    }

    private static final class MutableClock extends Clock {

        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        private void setInstant(Instant instant) {
            this.current = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
