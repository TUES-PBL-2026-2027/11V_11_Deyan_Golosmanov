package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Rating;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Everything the recommendation scorers need about the current user and their friends.
 *
 * @param userRatings         the user's ratings by title
 * @param loggedMedia         all titles the user logged (WATCHED or WATCHLIST, rated or not)
 * @param friends             accepted friends and their ratings
 * @param genresByMedia       genres for each rated title
 * @param averagePublicRating catalog average public rating (C) on the 0-10 scale
 */
public record RecommendationContext(
        Map<MediaKey, Rating> userRatings,
        Set<MediaKey> loggedMedia,
        List<FriendRatings> friends,
        Map<MediaKey, Set<Genre>> genresByMedia,
        double averagePublicRating) {

    public RecommendationContext {
        Objects.requireNonNull(userRatings, "userRatings");
        Objects.requireNonNull(loggedMedia, "loggedMedia");
        Objects.requireNonNull(friends, "friends");
        Objects.requireNonNull(genresByMedia, "genresByMedia");
        if (!Double.isFinite(averagePublicRating)
                || averagePublicRating < 0.0
                || averagePublicRating > ScoringConstants.PUBLIC_RATING_MAX) {
            throw new IllegalArgumentException(
                    "averagePublicRating must be between 0 and " + ScoringConstants.PUBLIC_RATING_MAX);
        }

        userRatings = Map.copyOf(userRatings);
        loggedMedia = Set.copyOf(loggedMedia);
        friends = List.copyOf(friends);
        genresByMedia = copyGenresByMedia(genresByMedia);
    }

    /**
     * Whether the user already has this title in their history (watched, watchlist, or rated).
     */
    public boolean hasLogged(MediaKey key) {
        Objects.requireNonNull(key, "key");
        return loggedMedia.contains(key) || userRatings.containsKey(key);
    }

    private static Map<MediaKey, Set<Genre>> copyGenresByMedia(Map<MediaKey, Set<Genre>> source) {
        Map<MediaKey, Set<Genre>> copy = new HashMap<>(source.size());
        for (Map.Entry<MediaKey, Set<Genre>> entry : source.entrySet()) {
            MediaKey key = Objects.requireNonNull(entry.getKey(), "genresByMedia key");
            Set<Genre> genres = Objects.requireNonNull(entry.getValue(), "genresByMedia value");
            copy.put(key, Set.copyOf(genres));
        }
        return Map.copyOf(copy);
    }
}
