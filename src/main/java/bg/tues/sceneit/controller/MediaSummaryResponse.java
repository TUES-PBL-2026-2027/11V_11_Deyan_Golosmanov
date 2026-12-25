package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.MediaType;

import java.util.List;

/**
 * A title as the API returns it in lists.
 */
public record MediaSummaryResponse(int tmdbId,
                                   MediaType type,
                                   String title,
                                   Integer releaseYear,
                                   String posterUrl,
                                   List<String> genres) {

    public static MediaSummaryResponse from(Media media) {
        MediaInfo info = media.info();
        return new MediaSummaryResponse(
                media.key().tmdbId(),
                media.key().type(),
                info.title(),
                info.releaseYear(),
                info.posterUrl(),
                info.genres().stream().map(Genre::name).toList());
    }
}
