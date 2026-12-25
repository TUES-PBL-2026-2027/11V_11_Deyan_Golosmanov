package bg.tues.sceneit.domain;

/**
 * Thrown when a value would break a rule of the domain, such as a rating of 11.
 */
public class DomainRuleException extends RuntimeException {

    public DomainRuleException(String message) {
        super(message);
    }
}
