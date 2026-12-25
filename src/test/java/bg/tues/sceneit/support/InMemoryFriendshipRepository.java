package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.FriendshipStatus;
import bg.tues.sceneit.repository.FriendshipRepository;
import org.springframework.dao.DuplicateKeyException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Keeps friendships in a list so service tests run without a database.
 */
public class InMemoryFriendshipRepository implements FriendshipRepository {

    private static final Comparator<Friendship> NEWEST_FIRST =
            Comparator.comparing(Friendship::createdAt).thenComparing(Friendship::id).reversed();

    private final List<Friendship> friendships = new ArrayList<>();
    private long nextId = 1L;

    @Override
    public Friendship save(Friendship friendship) {
        Objects.requireNonNull(friendship, "friendship");
        if (friendship.id() == null) {
            return insert(friendship);
        }
        return update(friendship);
    }

    @Override
    public Optional<Friendship> findById(long id) {
        return friendships.stream()
                .filter(friendship -> friendship.id() == id)
                .findFirst();
    }

    @Override
    public Optional<Friendship> findBetween(long userId, long otherUserId) {
        return friendships.stream()
                .filter(friendship -> isBetween(friendship, userId, otherUserId))
                .findFirst();
    }

    @Override
    public List<Friendship> findByUserIdAndStatus(long userId, FriendshipStatus status) {
        return friendships.stream()
                .filter(friendship -> involvesUser(friendship, userId) && friendship.status() == status)
                .sorted(NEWEST_FIRST)
                .toList();
    }

    @Override
    public void deleteById(long id) {
        friendships.removeIf(friendship -> friendship.id() == id);
    }

    private Friendship insert(Friendship friendship) {
        if (findBetween(friendship.requester().id(), friendship.addressee().id()).isPresent()) {
            throw new DuplicateKeyException("Friendship already exists between this pair of users");
        }
        Friendship saved = new Friendship(
                nextId++,
                friendship.requester(),
                friendship.addressee(),
                friendship.status(),
                friendship.createdAt(),
                friendship.respondedAt());
        friendships.add(saved);
        return saved;
    }

    private Friendship update(Friendship friendship) {
        for (int index = 0; index < friendships.size(); index++) {
            if (Objects.equals(friendships.get(index).id(), friendship.id())) {
                friendships.set(index, friendship);
                return friendship;
            }
        }
        throw new IllegalArgumentException("Unknown friendship id: " + friendship.id());
    }

    private static boolean isBetween(Friendship friendship, long userId, long otherUserId) {
        long requesterId = friendship.requester().id();
        long addresseeId = friendship.addressee().id();
        return (requesterId == userId && addresseeId == otherUserId)
                || (requesterId == otherUserId && addresseeId == userId);
    }

    private static boolean involvesUser(Friendship friendship, long userId) {
        return friendship.requester().id() == userId || friendship.addressee().id() == userId;
    }
}
