package bg.tues.sceneit.domain;

import java.util.Objects;

/**
 * Identifies a title. TMDB numbers movies and shows separately, so the id alone is not unique.
 */
public record MediaKey(int tmdbId, MediaType type) {

    public MediaKey {
        Objects.requireNonNull(type, "type");
        if (tmdbId <= 0) {
            throw new DomainRuleException("TMDB id must be a positive number");
        }
    }
}
