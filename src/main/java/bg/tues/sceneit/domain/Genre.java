package bg.tues.sceneit.domain;

import java.util.Objects;

public record Genre(int tmdbId, String name) {

    public Genre {
        Objects.requireNonNull(name, "name");
    }
}
