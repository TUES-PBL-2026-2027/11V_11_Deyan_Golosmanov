package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Locale;
import java.util.Objects;

/**
 * Creates new user accounts.
 */
@Service
public class UserRegistrationService {

    private static final String MISSING_VALUE = "";

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final RegistrationValidator validator;
    private final Clock clock;

    public UserRegistrationService(UserRepository userRepository,
                                   PasswordHasher passwordHasher,
                                   RegistrationValidator validator,
                                   Clock clock) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.validator = validator;
        this.clock = clock;
    }

    /**
     * Registers a new user and returns the saved account.
     *
     * @throws InvalidRegistrationException if the data breaks a rule
     * @throws UsernameTakenException       if the username is already in use
     * @throws EmailTakenException          if the email is already in use
     */
    public User register(String username, String email, String rawPassword) {
        String normalizedUsername = normalizeUsername(username);
        String normalizedEmail = normalizeEmail(email);
        validator.validate(normalizedUsername, normalizedEmail, rawPassword);
        ensureAvailable(normalizedUsername, normalizedEmail);

        User user = User.unsaved(normalizedUsername, normalizedEmail, passwordHasher.hash(rawPassword), clock.instant());
        return userRepository.save(user);
    }

    private String normalizeUsername(String username) {
        return Objects.requireNonNullElse(username, MISSING_VALUE).strip();
    }

    // Email addresses are compared case-insensitively in practice, so storing them lowercase keeps them unique.
    private String normalizeEmail(String email) {
        return Objects.requireNonNullElse(email, MISSING_VALUE).strip().toLowerCase(Locale.ROOT);
    }

    private void ensureAvailable(String username, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new UsernameTakenException(username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new EmailTakenException();
        }
    }
}
