package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.repository.FeedRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * Shows users what their accepted friends have watched.
 */
@Service
public class FeedService {

    static final int PAGE_SIZE = 20;

    private final FeedRepository feedRepository;
    private final FriendshipService friendshipService;

    public FeedService(FeedRepository feedRepository, FriendshipService friendshipService) {
        this.feedRepository = feedRepository;
        this.friendshipService = friendshipService;
    }

    /**
     * What all friends watched, most recently updated first.
     *
     * @param page page number, starting from 0
     */
    public List<FeedEntry> findFeed(long userId, int page) {
        List<Long> friendIds = friendshipService.findFriends(userId).stream().map(UserProfile::id).toList();
        return findPage(friendIds, page);
    }

    /**
     * What one friend watched, most recently updated first.
     *
     * @throws NotFoundException if there is no such user or the two are not friends
     */
    public List<FeedEntry> findFriendHistory(long userId, String friendUsername, int page) {
        UserProfile friend = friendshipService.findFriends(userId).stream()
                .filter(profile -> profile.username().equalsIgnoreCase(friendUsername))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Friend not found"));
        return findPage(List.of(friend.id()), page);
    }

    private List<FeedEntry> findPage(Collection<Long> userIds, int page) {
        if (page < 0) {
            throw new DomainRuleException("Page cannot be negative");
        }
        return feedRepository.findWatched(userIds, (long) page * PAGE_SIZE, PAGE_SIZE);
    }
}
