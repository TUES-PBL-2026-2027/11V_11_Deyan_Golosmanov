package bg.tues.sceneit.service;

public class UsernameTakenException extends ConflictException {

    public UsernameTakenException(String username) {
        super("Username '" + username + "' is already taken");
    }
}
