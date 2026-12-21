package bg.tues.sceneit.service;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Checks registration data against SceneIt's account rules.
 */
@Component
public class RegistrationValidator {

    static final int USERNAME_MIN_LENGTH = 3;
    static final int USERNAME_MAX_LENGTH = 30;
    static final int EMAIL_MAX_LENGTH = 255;
    static final int PASSWORD_MIN_LENGTH = 8;
    // BCrypt only reads the first 72 bytes, so a longer password would silently lose its tail.
    static final int PASSWORD_MAX_BYTES = 72;

    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_.]+");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

    /**
     * Expects the username and email already trimmed and normalized.
     *
     * @throws InvalidRegistrationException on the first rule that is broken
     */
    public void validate(String username, String email, String rawPassword) {
        validateUsername(username);
        validateEmail(email);
        validatePassword(rawPassword);
    }

    private void validateUsername(String username) {
        if (username.length() < USERNAME_MIN_LENGTH || username.length() > USERNAME_MAX_LENGTH) {
            throw new InvalidRegistrationException(
                    "Username must be between " + USERNAME_MIN_LENGTH + " and " + USERNAME_MAX_LENGTH + " characters");
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new InvalidRegistrationException("Username may contain only letters, digits, '_' and '.'");
        }
    }

    private void validateEmail(String email) {
        if (email.length() > EMAIL_MAX_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidRegistrationException("Email address is not valid");
        }
    }

    private void validatePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < PASSWORD_MIN_LENGTH) {
            throw new InvalidRegistrationException(
                    "Password must be at least " + PASSWORD_MIN_LENGTH + " characters");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw new InvalidRegistrationException("Password must be at most " + PASSWORD_MAX_BYTES + " bytes");
        }
    }
}
