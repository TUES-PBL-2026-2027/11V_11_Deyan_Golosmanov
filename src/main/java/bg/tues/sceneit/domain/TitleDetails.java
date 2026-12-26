package bg.tues.sceneit.domain;

import java.util.Objects;

/**
 * A title with the parts that only its own page shows. They are not stored, so they always come from the catalog.
 *
 * @param overview    what the title is about, or {@code null} if unknown
 * @param backdropUrl full URL of a wide picture, or {@code null} if there is none
 */
public record TitleDetails(Media media, String overview, String backdropUrl) {

    public TitleDetails {
        Objects.requireNonNull(media, "media");
    }
}
