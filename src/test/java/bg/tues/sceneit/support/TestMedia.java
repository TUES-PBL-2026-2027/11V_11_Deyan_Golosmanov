package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Show;

import java.util.List;

/**
 * Short ways to create titles that are not saved yet, as the catalog returns them.
 */
public final class TestMedia {

    private static final int RELEASE_YEAR = 2010;
    private static final int RUNTIME_MINUTES = 148;
    private static final int SEASON_COUNT = 5;

    private TestMedia() {
    }

    public static Media movie(int tmdbId, String title, Genre... genres) {
        return movie(tmdbId, title, null, genres);
    }

    public static Media movie(int tmdbId, String title, PublicRating publicRating, Genre... genres) {
        return new Movie(null, tmdbId, info(title, publicRating, genres), RUNTIME_MINUTES);
    }

    public static Media show(int tmdbId, String title, Genre... genres) {
        return new Show(null, tmdbId, info(title, null, genres), SEASON_COUNT);
    }

    private static MediaInfo info(String title, PublicRating publicRating, Genre... genres) {
        return new MediaInfo(title, RELEASE_YEAR, null, List.of(genres), publicRating);
    }
}
