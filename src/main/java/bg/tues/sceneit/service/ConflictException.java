package bg.tues.sceneit.service;

/**
 * Thrown when a request is valid but clashes with what is already stored.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
