package bg.tues.sceneit.domain;

/**
 * A user's score for a title. A {@code Rating} outside 1-10 cannot exist.
 */
public record Rating(int value) {

    public static final int MIN = 1;
    public static final int MAX = 10;

    public Rating {
        if (value < MIN || value > MAX) {
            throw new DomainRuleException("Rating must be between " + MIN + " and " + MAX);
        }
    }
}
