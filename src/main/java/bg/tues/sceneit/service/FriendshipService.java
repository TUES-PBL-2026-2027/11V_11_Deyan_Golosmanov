package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.FriendshipStatus;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.repository.FriendshipRepository;
import bg.tues.sceneit.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Manages friend requests and accepted friendships between users.
 */
@Service
public class FriendshipService {

    private static final String MISSING_VALUE = "";
    private static final String USERNAME_REQUIRED = "Username is required";
    private static final String SELF_REQUEST_MESSAGE = "You cannot send a friend request to yourself";
    private static final String REQUEST_NOT_FOUND = "Friend request was not found";
    private static final Comparator<UserProfile> BY_USERNAME = Comparator.comparing(UserProfile::username);

    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public FriendshipService(FriendshipRepository friendshipRepository,
                             UserRepository userRepository,
                             Clock clock) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    /**
     * Sends a friend request to the given username, or reopens a previously declined request on the same row.
     */
    @Transactional
    public Friendship sendRequest(UserProfile requester, String targetUsername) {
        Objects.requireNonNull(requester, "requester");
        UserProfile addressee = findUserByUsername(requireUsername(targetUsername));
        // The domain rejects this as well, but as invalid input (400); for the API it is a conflict (409).
        if (requester.id() == addressee.id()) {
            throw new ConflictException(SELF_REQUEST_MESSAGE);
        }
        return friendshipRepository.findBetween(requester.id(), addressee.id())
                .map(existing -> reopenDeclinedRequest(existing, requester, addressee))
                .orElseGet(() -> friendshipRepository.save(Friendship.request(requester, addressee, clock.instant())));
    }

    public List<Friendship> listIncomingRequests(long userId) {
        return friendshipRepository.findByUserIdAndStatus(userId, FriendshipStatus.PENDING).stream()
                .filter(friendship -> friendship.addressee().id() == userId)
                .toList();
    }

    public List<Friendship> listOutgoingRequests(long userId) {
        return friendshipRepository.findByUserIdAndStatus(userId, FriendshipStatus.PENDING).stream()
                .filter(friendship -> friendship.requester().id() == userId)
                .toList();
    }

    @Transactional
    public Friendship acceptRequest(long userId, long requestId) {
        Friendship request = findPendingRequestForAddressee(userId, requestId);
        return friendshipRepository.save(request.accept(clock.instant()));
    }

    @Transactional
    public Friendship declineRequest(long userId, long requestId) {
        Friendship request = findPendingRequestForAddressee(userId, requestId);
        return friendshipRepository.save(request.decline(clock.instant()));
    }

    public List<UserProfile> listFriends(long userId) {
        return friendshipRepository.findByUserIdAndStatus(userId, FriendshipStatus.ACCEPTED).stream()
                .map(friendship -> friendship.friendOf(userId))
                .sorted(BY_USERNAME)
                .toList();
    }

    public boolean areFriends(long userId, long otherUserId) {
        return findAcceptedFriendship(userId, otherUserId).isPresent();
    }

    @Transactional
    public void removeFriend(long userId, String friendUsername) {
        String normalizedUsername = requireUsername(friendUsername);
        UserProfile otherUser = findUserByUsername(normalizedUsername);
        Friendship friendship = findAcceptedFriendship(userId, otherUser.id())
                .orElseThrow(() -> new NotFoundException("You are not friends with '" + normalizedUsername + "'"));
        friendshipRepository.deleteById(friendship.id());
    }

    private Optional<Friendship> findAcceptedFriendship(long userId, long otherUserId) {
        return friendshipRepository.findBetween(userId, otherUserId)
                .filter(friendship -> friendship.status() == FriendshipStatus.ACCEPTED);
    }

    private Friendship reopenDeclinedRequest(Friendship existing, UserProfile requester, UserProfile addressee) {
        if (existing.status() == FriendshipStatus.ACCEPTED) {
            throw new ConflictException("You are already friends with '" + addressee.username() + "'");
        }
        if (existing.status() == FriendshipStatus.PENDING) {
            throw new ConflictException("A friend request between you and '" + addressee.username() + "' is already pending");
        }
        return friendshipRepository.save(existing.requestAgain(requester, addressee, clock.instant()));
    }

    private Friendship findPendingRequestForAddressee(long userId, long requestId) {
        return friendshipRepository.findById(requestId)
                .filter(friendship -> friendship.status() == FriendshipStatus.PENDING)
                .filter(friendship -> friendship.addressee().id() == userId)
                .orElseThrow(() -> new NotFoundException(REQUEST_NOT_FOUND));
    }

    private UserProfile findUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(User::profile)
                .orElseThrow(() -> new NotFoundException("User '" + username + "' was not found"));
    }

    private String requireUsername(String username) {
        String normalized = Objects.requireNonNullElse(username, MISSING_VALUE).strip();
        if (normalized.isEmpty()) {
            throw new DomainRuleException(USERNAME_REQUIRED);
        }
        return normalized;
    }
}
