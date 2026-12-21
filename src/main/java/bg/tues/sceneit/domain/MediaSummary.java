package bg.tues.sceneit.domain;

import java.util.List;
import java.util.Objects;

/**
 * A movie or show as found in the catalog, with what a search result needs to show.
 *
 * @param tmdbId      id of the title in TMDB
 * @param type        movie or show
 * @param title       display title
 * @param releaseYear year of the first release, or {@code null} if unknown
 * @param posterUrl   full poster image URL, or {@code null} if there is no poster
 * @param genres      genre names, possibly empty
 */
public record MediaSummary(long tmdbId,
                           MediaType type,
                           String title,
                           Integer releaseYear,
                           String posterUrl,
                           List<String> genres) {

    public MediaSummary {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(title, "title");
        genres = List.copyOf(genres);
    }
}
