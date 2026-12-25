package bg.tues.sceneit.domain;

import java.util.List;
import java.util.Objects;

/**
 * What movies and shows have in common.
 *
 * @param title        display title
 * @param releaseYear  year of the first release, or {@code null} if unknown
 * @param posterUrl    full poster image URL, or {@code null} if there is no poster
 * @param genres       possibly empty
 * @param publicRating rating by the TMDB community, or {@code null} if unknown
 */
public record MediaInfo(String title,
                        Integer releaseYear,
                        String posterUrl,
                        List<Genre> genres,
                        PublicRating publicRating) {

    public MediaInfo {
        Objects.requireNonNull(title, "title");
        genres = List.copyOf(genres);
    }
}
