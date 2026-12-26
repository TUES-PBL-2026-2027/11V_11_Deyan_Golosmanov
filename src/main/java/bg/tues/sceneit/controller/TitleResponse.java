package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.service.TitleOverview;

import java.util.List;

/**
 * One title as its own page shows it.
 *
 * @param publicRating average rating on TMDB, or {@code null} if nobody has voted
 * @param ownLog       the logged-in user's log, or {@code null}
 */
public record TitleResponse(MediaSummaryResponse media,
                            String length,
                            String overview,
                            String backdropUrl,
                            Double publicRating,
                            WatchLogResponse ownLog,
                            List<FeedEntryResponse> friendLogs) {

    public static TitleResponse from(TitleOverview title) {
        Media media = title.details().media();
        return new TitleResponse(
                MediaSummaryResponse.from(media),
                media.describeLength(),
                title.details().overview(),
                title.details().backdropUrl(),
                averageOrNull(media.info().publicRating()),
                title.ownLog() == null ? null : WatchLogResponse.from(title.ownLog()),
                title.friendLogs().stream().map(FeedEntryResponse::from).toList());
    }

    // A title without votes has the average 0, which would look like a very bad rating.
    private static Double averageOrNull(PublicRating rating) {
        return rating == null || rating.voteCount() == 0 ? null : rating.average();
    }
}
