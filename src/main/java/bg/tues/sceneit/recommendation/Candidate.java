package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.PublicRating;

import java.util.Objects;
import java.util.Set;

/**
 * A title considered for recommendation.
 *
 * @param key          unique media identifier
 * @param title        display title
 * @param genres       genres of the title, possibly empty
 * @param publicRating TMDB community rating, or {@code null} if unknown
 */
public record Candidate(MediaKey key, String title, Set<Genre> genres, PublicRating publicRating) {

    public Candidate {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        if (title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        Objects.requireNonNull(genres, "genres");
        genres = Set.copyOf(genres);
    }
}
