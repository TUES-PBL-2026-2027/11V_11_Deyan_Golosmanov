package bg.tues.sceneit.support;

import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.MediaSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Catalog with a fixed list of titles, so tests never call TMDB. It records each query it receives.
 */
public class FakeMediaCatalog implements MediaCatalog {

    private final List<MediaSummary> titles;
    private final List<String> receivedQueries = new ArrayList<>();

    public FakeMediaCatalog(List<MediaSummary> titles) {
        this.titles = List.copyOf(titles);
    }

    @Override
    public List<MediaSummary> search(String query) {
        receivedQueries.add(query);
        String lowerQuery = query.toLowerCase(Locale.ROOT);
        return titles.stream()
                .filter(title -> title.title().toLowerCase(Locale.ROOT).contains(lowerQuery))
                .toList();
    }

    public List<String> receivedQueries() {
        return List.copyOf(receivedQueries);
    }
}
