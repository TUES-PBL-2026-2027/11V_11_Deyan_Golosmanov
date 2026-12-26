package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Rating;

/**
 * Tuning constants shared by the recommendation scorers and engine.
 */
public final class ScoringConstants {

    public static final double MIN_SCORE = 0.0;
    public static final double MAX_SCORE = 1.0;

    public static final double RATING_SPAN = Rating.MAX - Rating.MIN;
    public static final double PUBLIC_RATING_MAX = 10.0;
    public static final double PERCENT_SCALE = 100.0;

    // Prior title count dampens trust when two users share only a few rated titles.
    public static final int FRIEND_TRUST_PRIOR_TITLES = 5;
    public static final double FRIEND_MAX_WEIGHT = 0.6;
    public static final double FRIEND_WEIGHT_PRIOR = 1.0;
    public static final int MIN_SHARED_TITLES_FOR_MATCH_PERCENT = 3;

    // Bayesian smoothing pulls low-vote titles toward a typical TMDB rating. It is a fixed number and not the average
    // of our stored titles: people mostly log good films, so that average would lift unknown titles too high.
    public static final int PUBLIC_MIN_VOTES = 500;
    public static final double PUBLIC_WEIGHT = 0.3;
    public static final double TYPICAL_PUBLIC_RATING = 6.5;

    public static final int GENRE_PRIOR_RATINGS = 3;
    public static final double GENRE_NEUTRAL_SCORE = 0.5;
    public static final double GENRE_NEUTRAL_OFFSET = 0.0;
    public static final double GENRE_OFFSET_SCALE = 6.0;
    public static final double GENRE_WEIGHT = 0.2;
    // A smaller preference is not worth telling the user "you rate this genre highly".
    public static final double GENRE_REASON_MIN_OFFSET = 0.3;

    public static final int FRIEND_SCORER_ORDER = 1;
    public static final int PUBLIC_SCORER_ORDER = 2;
    public static final int GENRE_SCORER_ORDER = 3;

    private ScoringConstants() {
    }
}
