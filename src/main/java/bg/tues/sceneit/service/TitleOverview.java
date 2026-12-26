package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.domain.TitleDetails;
import bg.tues.sceneit.domain.WatchLog;

import java.util.List;

/**
 * Everything one user can see about a title.
 *
 * @param ownLog     the user's own log of the title, or {@code null} if there is none
 * @param friendLogs logs of friends who watched the title
 */
public record TitleOverview(TitleDetails details, WatchLog ownLog, List<FeedEntry> friendLogs) {
}
