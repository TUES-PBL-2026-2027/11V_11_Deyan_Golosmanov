package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.Comment;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import bg.tues.sceneit.repository.CommentRepository;
import bg.tues.sceneit.repository.WatchLogRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;

/**
 * Lets the owner of a watch log and their accepted friends discuss it.
 */
@Service
public class CommentService {

    private static final String LOG_NOT_FOUND = "Log not found";
    private static final String COMMENT_NOT_FOUND = "Comment not found";

    private final CommentRepository commentRepository;
    private final WatchLogRepository watchLogRepository;
    private final FriendshipService friendshipService;
    private final Clock clock;

    public CommentService(CommentRepository commentRepository,
                          WatchLogRepository watchLogRepository,
                          FriendshipService friendshipService,
                          Clock clock) {
        this.commentRepository = commentRepository;
        this.watchLogRepository = watchLogRepository;
        this.friendshipService = friendshipService;
        this.clock = clock;
    }

    /**
     * @throws NotFoundException if the user may not see the log
     */
    public Comment addComment(UserProfile author, long watchLogId, String text) {
        requireVisibleLog(author.id(), watchLogId);
        return commentRepository.save(Comment.unsaved(watchLogId, author, text, clock.instant()));
    }

    /**
     * The comments on a log, oldest first.
     *
     * @throws NotFoundException if the user may not see the log
     */
    public List<Comment> findComments(long userId, long watchLogId) {
        requireVisibleLog(userId, watchLogId);
        return commentRepository.findByWatchLogId(watchLogId);
    }

    /**
     * Deletes the user's own comment. This also works after a friendship has ended, so users stay in control of
     * what they wrote.
     *
     * @throws NotFoundException if there is no such comment or someone else wrote it
     */
    public void deleteComment(long userId, long commentId) {
        commentRepository.findById(commentId)
                .filter(comment -> comment.author().id() == userId)
                .orElseThrow(() -> new NotFoundException(COMMENT_NOT_FOUND));
        commentRepository.deleteById(commentId);
    }

    private void requireVisibleLog(long userId, long watchLogId) {
        watchLogRepository.findById(watchLogId)
                .filter(log -> log.isOwnedBy(userId) || isVisibleToFriend(userId, log))
                .orElseThrow(() -> new NotFoundException(LOG_NOT_FOUND));
    }

    // A watchlist entry never appears in the feed, so friends must not be able to reach it through comments either.
    private boolean isVisibleToFriend(long userId, WatchLog log) {
        return log.entry().status() == WatchStatus.WATCHED && friendshipService.areFriends(userId, log.userId());
    }
}
