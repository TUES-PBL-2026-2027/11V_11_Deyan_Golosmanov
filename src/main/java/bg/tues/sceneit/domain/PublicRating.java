package bg.tues.sceneit.domain;

/**
 * What the TMDB community thinks of a title.
 *
 * @param average   average vote from 0 to 10
 * @param voteCount number of votes behind the average; 0 means nobody has voted yet
 */
public record PublicRating(double average, int voteCount) {

    private static final double MAX_AVERAGE = 10;

    public PublicRating {
        if (!isValid(average, voteCount)) {
            throw new DomainRuleException("Public rating is out of range");
        }
    }

    public static boolean isValid(double average, int voteCount) {
        return average >= 0 && average <= MAX_AVERAGE && voteCount >= 0;
    }
}
