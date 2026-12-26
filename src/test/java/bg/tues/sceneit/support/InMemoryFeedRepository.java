package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import bg.tues.sceneit.repository.CommentRepository;
import bg.tues.sceneit.repository.FeedRepository;
import bg.tues.sceneit.repository.WatchLogRepository;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/**
 * Builds the feed from the other in-memory repositories. The author's name is made up from the user id.
 */
public class InMemoryFeedRepository implements FeedRepository {

    private final WatchLogRepository watchLogRepository;
    private final CommentRepository commentRepository;

    public InMemoryFeedRepository(WatchLogRepository watchLogRepository, CommentRepository commentRepository) {
        this.watchLogRepository = watchLogRepository;
        this.commentRepository = commentRepository;
    }

    @Override
    public List<FeedEntry> findWatched(Collection<Long> userIds, long offset, int limit) {
        return watched(userIds)
                .skip(offset)
                .limit(limit)
                .map(this::toEntry)
                .toList();
    }

    @Override
    public List<FeedEntry> findWatchedTitle(Collection<Long> userIds, MediaKey key) {
        return watched(userIds).filter(log -> log.media().key().equals(key)).map(this::toEntry).toList();
    }

    private Stream<WatchLog> watched(Collection<Long> userIds) {
        return watchLogRepository.findByUserIds(userIds).stream()
                .filter(log -> log.entry().status() == WatchStatus.WATCHED);
    }

    private FeedEntry toEntry(WatchLog log) {
        UserProfile author = new UserProfile(log.userId(), "user" + log.userId());
        return new FeedEntry(author, log, commentRepository.findByWatchLogId(log.id()).size());
    }
}
