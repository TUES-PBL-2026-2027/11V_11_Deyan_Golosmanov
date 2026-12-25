package bg.tues.sceneit.catalog;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Show;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Turns one TMDB title into a SceneIt {@link Movie} or {@link Show}.
 */
@Component
class TmdbTitleMapper {

    private static final int YEAR_LENGTH = 4;

    private final TmdbGenreNames genreNames;
    private final String imageBaseUrl;

    TmdbTitleMapper(TmdbGenreNames genreNames, TmdbProperties properties) {
        this.genreNames = genreNames;
        this.imageBaseUrl = properties.imageBaseUrl();
    }

    Media toMedia(TmdbTitle title, MediaType type) {
        return switch (type) {
            case MOVIE -> new Movie(null, title.id(), info(title, title.title(), title.releaseDate()),
                    positiveOrNull(title.runtime()));
            case SHOW -> new Show(null, title.id(), info(title, title.name(), title.firstAirDate()),
                    positiveOrNull(title.numberOfSeasons()));
        };
    }

    private MediaInfo info(TmdbTitle title, String displayTitle, String releaseDate) {
        return new MediaInfo(
                displayTitle,
                releaseYear(releaseDate),
                posterUrl(title.posterPath()),
                genres(title),
                publicRating(title));
    }

    private Integer releaseYear(String date) {
        if (date == null || date.length() < YEAR_LENGTH) {
            return null;
        }
        return Integer.valueOf(date.substring(0, YEAR_LENGTH));
    }

    private String posterUrl(String posterPath) {
        return posterPath == null ? null : imageBaseUrl + posterPath;
    }

    private List<Genre> genres(TmdbTitle title) {
        if (title.genres() != null) {
            return title.genres().stream().map(genre -> new Genre(genre.id(), genre.name())).toList();
        }
        return title.genreIds() == null ? List.of() : genreNames.genresFor(title.genreIds());
    }

    private PublicRating publicRating(TmdbTitle title) {
        if (title.voteAverage() == null || title.voteCount() == null) {
            return null;
        }
        return new PublicRating(title.voteAverage(), title.voteCount());
    }

    // TMDB sends 0 when it does not know the length.
    private Integer positiveOrNull(Integer length) {
        return length == null || length == 0 ? null : length;
    }
}
