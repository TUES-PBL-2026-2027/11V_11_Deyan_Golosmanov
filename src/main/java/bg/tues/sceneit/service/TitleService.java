package bg.tues.sceneit.service;

import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.TitleDetails;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.repository.FeedRepository;
import bg.tues.sceneit.repository.WatchLogRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Shows one title together with what the user and the user's friends logged about it.
 */
@Service
public class TitleService {

    private final MediaCatalog mediaCatalog;
    private final WatchLogRepository watchLogRepository;
    private final FeedRepository feedRepository;
    private final FriendshipService friendshipService;

    public TitleService(MediaCatalog mediaCatalog,
                        WatchLogRepository watchLogRepository,
                        FeedRepository feedRepository,
                        FriendshipService friendshipService) {
        this.mediaCatalog = mediaCatalog;
        this.watchLogRepository = watchLogRepository;
        this.feedRepository = feedRepository;
        this.friendshipService = friendshipService;
    }

    /**
     * @throws NotFoundException if the catalog does not know the title
     */
    public TitleOverview findTitle(long userId, MediaKey key) {
        TitleDetails details = mediaCatalog.findDetails(key)
                .orElseThrow(() -> new NotFoundException("Title not found"));
        return new TitleOverview(details, findOwnLog(userId, key), findFriendLogs(userId, key));
    }

    private WatchLog findOwnLog(long userId, MediaKey key) {
        return watchLogRepository.findByUserIds(List.of(userId)).stream()
                .filter(log -> log.media().key().equals(key))
                .findFirst()
                .orElse(null);
    }

    private List<FeedEntry> findFriendLogs(long userId, MediaKey key) {
        List<Long> friendIds = friendshipService.findFriends(userId).stream().map(UserProfile::id).toList();
        return feedRepository.findWatchedTitle(friendIds, key);
    }
}
