package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.repository.UserRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Keeps users in a list so service tests run without a database.
 */
public class InMemoryUserRepository implements UserRepository {

    private final List<User> users = new ArrayList<>();

    @Override
    public User save(User user) {
        long nextId = users.size() + 1L;
        User saved = new User(nextId, user.username(), user.email(), user.passwordHash(), user.createdAt());
        users.add(saved);
        return saved;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return users.stream().filter(user -> user.username().equalsIgnoreCase(username)).findFirst();
    }

    @Override
    public boolean existsByUsername(String username) {
        return findByUsername(username).isPresent();
    }

    @Override
    public boolean existsByEmail(String email) {
        return users.stream().anyMatch(user -> user.email().equals(email));
    }
}
