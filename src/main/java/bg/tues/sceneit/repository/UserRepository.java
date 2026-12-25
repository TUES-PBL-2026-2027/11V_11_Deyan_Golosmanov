package bg.tues.sceneit.repository;

import bg.tues.sceneit.domain.User;

import java.util.Optional;

/**
 * Storage for users. Usernames are compared without regard to upper and lower case.
 */
public interface UserRepository {

    /**
     * Saves a new user and returns it with the id assigned by the storage.
     */
    User save(User user);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
