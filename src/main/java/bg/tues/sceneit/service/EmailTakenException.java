package bg.tues.sceneit.service;

public class EmailTakenException extends ConflictException {

    public EmailTakenException() {
        // The address is left out of the message so it is not echoed back or logged.
        super("An account with this email already exists");
    }
}
