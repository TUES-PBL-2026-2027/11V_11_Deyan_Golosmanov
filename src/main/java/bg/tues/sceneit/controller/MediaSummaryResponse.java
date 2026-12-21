package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.MediaSummary;
import bg.tues.sceneit.domain.MediaType;

import java.util.List;

/**
 * One search result as the API returns it.
 */
public record MediaSummaryResponse(long tmdbId,
                                   MediaType type,
                                   String title,
                                   Integer releaseYear,
                                   String posterUrl,
                                   List<String> genres) {

    public static MediaSummaryResponse from(MediaSummary summary) {
        return new MediaSummaryResponse(
                summary.tmdbId(),
                summary.type(),
                summary.title(),
                summary.releaseYear(),
                summary.posterUrl(),
                summary.genres());
    }
}
