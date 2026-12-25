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
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns one TMDB title into a SceneIt {@link Movie} or {@link Show}.
 */
@Component
class TmdbTitleMapper {

    private static final Pattern DATE_STARTING_WITH_YEAR = Pattern.compile("(\\d{4})-.*");
    // The range that the media table accepts.
    private static final int MIN_YEAR = 1870;
    private static final int MAX_YEAR = 2100;

    private final TmdbGenreNames genreNames;
    private final String imageBaseUrl;

    TmdbTitleMapper(TmdbGenreNames genreNames, TmdbProperties properties) {
        this.genreNames = genreNames;
        this.imageBaseUrl = properties.imageBaseUrl();
    }

    /**
     * Returns empty for a title without a name, because users could not recognise it.
     */
    Optional<Media> toMedia(TmdbTitle title, MediaType type) {
        String displayTitle = type == MediaType.MOVIE ? title.title() : title.name();
        if (displayTitle == null) {
            return Optional.empty();
        }
        return Optional.of(switch (type) {
            case MOVIE -> new Movie(null, title.id(), info(title, displayTitle, title.releaseDate()),
                    positiveOrNull(title.runtime()));
            case SHOW -> new Show(null, title.id(), info(title, displayTitle, title.firstAirDate()),
                    positiveOrNull(title.numberOfSeasons()));
        });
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
        Matcher matcher = DATE_STARTING_WITH_YEAR.matcher(Objects.requireNonNullElse(date, ""));
        if (!matcher.matches()) {
            return null;
        }
        int year = Integer.parseInt(matcher.group(1));
        return year < MIN_YEAR || year > MAX_YEAR ? null : year;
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
        if (title.voteAverage() == null || title.voteCount() == null
                || !PublicRating.isValid(title.voteAverage(), title.voteCount())) {
            return null;
        }
        return new PublicRating(title.voteAverage(), title.voteCount());
    }

    // TMDB sends 0 when it does not know the length.
    private Integer positiveOrNull(Integer length) {
        return length == null || length == 0 ? null : length;
    }
}
