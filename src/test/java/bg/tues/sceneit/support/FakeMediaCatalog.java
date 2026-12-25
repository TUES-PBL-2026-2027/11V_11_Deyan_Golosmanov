package bg.tues.sceneit.support;

import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Catalog with a fixed list of titles, so tests never call TMDB. It records what it was asked for.
 */
public class FakeMediaCatalog implements MediaCatalog {

    private final List<Media> titles;
    private final List<String> receivedQueries = new ArrayList<>();
    private final List<MediaKey> requestedKeys = new ArrayList<>();

    public FakeMediaCatalog(List<Media> titles) {
        this.titles = List.copyOf(titles);
    }

    @Override
    public List<Media> search(String query) {
        receivedQueries.add(query);
        String lowerQuery = query.toLowerCase(Locale.ROOT);
        return titles.stream()
                .filter(media -> media.info().title().toLowerCase(Locale.ROOT).contains(lowerQuery))
                .toList();
    }

    @Override
    public Optional<Media> find(MediaKey key) {
        requestedKeys.add(key);
        return titles.stream().filter(media -> media.key().equals(key)).findFirst();
    }

    public List<String> receivedQueries() {
        return List.copyOf(receivedQueries);
    }

    public List<MediaKey> requestedKeys() {
        return List.copyOf(requestedKeys);
    }
}
