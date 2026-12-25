package bg.tues.sceneit.repository;

import bg.tues.sceneit.domain.Comment;

import java.util.List;
import java.util.Optional;

/**
 * Storage for comments on watch logs.
 */
public interface CommentRepository {

    /**
     * Saves a new comment and returns it with the id assigned by the storage.
     */
    Comment save(Comment comment);

    Optional<Comment> findById(long id);

    /**
     * The comments on one log, oldest first.
     */
    List<Comment> findByWatchLogId(long watchLogId);

    void deleteById(long id);
}
