package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import bg.tues.sceneit.service.FriendshipService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Users, friendships and logs in memory, for tests of features that combine them.
 */
public class SocialFixture {

    public static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    public final InMemoryUserRepository users = new InMemoryUserRepository();
    public final InMemoryFriendshipRepository friendships = new InMemoryFriendshipRepository();
    public final InMemoryMediaRepository media = new InMemoryMediaRepository();
    public final InMemoryWatchLogRepository logs = new InMemoryWatchLogRepository();
    public final FriendshipService friendshipService = new FriendshipService(friendships, users, CLOCK);

    public UserProfile addUser(String username) {
        return users.save(User.unsaved(username, username + "@example.com", "stored-hash", NOW)).profile();
    }

    public void befriend(UserProfile one, UserProfile other) {
        friendships.save(Friendship.request(one, other, NOW).accept(NOW));
    }

    public void askWithoutAnswer(UserProfile requester, UserProfile addressee) {
        friendships.save(Friendship.request(requester, addressee, NOW));
    }

    public WatchLog watched(UserProfile user, Media title, Integer rating) {
        return log(user, title, WatchStatus.WATCHED, rating == null ? null : new Rating(rating));
    }

    public WatchLog wantsToWatch(UserProfile user, Media title) {
        return log(user, title, WatchStatus.WATCHLIST, null);
    }

    private WatchLog log(UserProfile user, Media title, WatchStatus status, Rating rating) {
        return logs.save(WatchLog.unsaved(user.id(), media.save(title), new WatchEntry(status, rating, null, null)));
    }
}
