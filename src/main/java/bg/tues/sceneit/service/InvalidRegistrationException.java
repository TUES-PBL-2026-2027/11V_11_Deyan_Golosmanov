package bg.tues.sceneit.service;

/**
 * Thrown when registration data breaks a rule, such as a username that is too short.
 */
public class InvalidRegistrationException extends RuntimeException {

    public InvalidRegistrationException(String message) {
        super(message);
    }
}
