package bg.tues.sceneit.support;

import bg.tues.sceneit.catalog.CatalogUnavailableException;
import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.TitleDetails;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Catalog with a fixed list of titles, so tests never call TMDB. It records what it was asked for.
 */
public class FakeMediaCatalog implements MediaCatalog {

    private final List<Media> titles;
    private final Map<MediaKey, List<Media>> similarTitles = new HashMap<>();
    private List<Media> popularTitles = List.of();
    private boolean down;
    private final List<String> receivedQueries = new ArrayList<>();
    private final List<MediaKey> requestedKeys = new ArrayList<>();

    public FakeMediaCatalog(List<Media> titles) {
        this.titles = List.copyOf(titles);
    }

    @Override
    public List<Media> search(String query) {
        failIfDown();
        receivedQueries.add(query);
        String lowerQuery = query.toLowerCase(Locale.ROOT);
        return titles.stream()
                .filter(media -> media.info().title().toLowerCase(Locale.ROOT).contains(lowerQuery))
                .toList();
    }

    @Override
    public Optional<Media> find(MediaKey key) {
        failIfDown();
        requestedKeys.add(key);
        return titles.stream().filter(media -> media.key().equals(key)).findFirst();
    }

    @Override
    public Optional<TitleDetails> findDetails(MediaKey key) {
        return find(key).map(media -> new TitleDetails(media, "About " + media.info().title(), null));
    }

    @Override
    public List<Media> findSimilar(MediaKey key) {
        failIfDown();
        requestedKeys.add(key);
        return similarTitles.getOrDefault(key, List.of());
    }

    @Override
    public List<Media> findPopular() {
        failIfDown();
        return popularTitles;
    }

    public void setSimilar(MediaKey key, Media... titles) {
        similarTitles.put(key, List.of(titles));
    }

    public void setPopular(Media... titles) {
        popularTitles = List.of(titles);
    }

    public void goDown() {
        down = true;
    }

    private void failIfDown() {
        if (down) {
            throw new CatalogUnavailableException(new IllegalStateException("The fake catalog is down"));
        }
    }

    public List<String> receivedQueries() {
        return List.copyOf(receivedQueries);
    }

    public List<MediaKey> requestedKeys() {
        return List.copyOf(requestedKeys);
    }
}
