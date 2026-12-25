package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.Comment;
import bg.tues.sceneit.repository.CommentRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps comments in a map, in the order they were written, so service tests run without a database.
 */
public class InMemoryCommentRepository implements CommentRepository {

    private final Map<Long, Comment> comments = new LinkedHashMap<>();
    private long lastId;

    @Override
    public Comment save(Comment comment) {
        lastId++;
        Comment saved = new Comment(
                lastId, comment.watchLogId(), comment.author(), comment.text(), comment.createdAt());
        comments.put(lastId, saved);
        return saved;
    }

    @Override
    public Optional<Comment> findById(long id) {
        return Optional.ofNullable(comments.get(id));
    }

    @Override
    public List<Comment> findByWatchLogId(long watchLogId) {
        return comments.values().stream().filter(comment -> comment.watchLogId() == watchLogId).toList();
    }

    @Override
    public void deleteById(long id) {
        comments.remove(id);
    }
}
