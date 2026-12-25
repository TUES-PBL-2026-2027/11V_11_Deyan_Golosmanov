package bg.tues.sceneit.service;

/**
 * Thrown when something does not exist or the user may not know that it does. Both cases look the same to the
 * caller, so the API does not reveal other people's data.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
