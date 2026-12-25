package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Show;
import bg.tues.sceneit.repository.MediaRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Keeps titles in a map so service tests run without a database.
 */
public class InMemoryMediaRepository implements MediaRepository {

    private final Map<MediaKey, Media> media = new LinkedHashMap<>();

    @Override
    public Optional<Media> findByKey(MediaKey key) {
        return Optional.ofNullable(media.get(key));
    }

    @Override
    public Media save(Media title) {
        long id = findByKey(title.key()).map(Media::id).orElse(media.size() + 1L);
        Media saved = switch (title) {
            case Movie movie -> new Movie(id, movie.key().tmdbId(), movie.info(), movie.runtimeMinutes());
            case Show show -> new Show(id, show.key().tmdbId(), show.info(), show.seasonCount());
            default -> throw new IllegalArgumentException("Unknown kind of media: " + title.getClass());
        };
        media.put(saved.key(), saved);
        return saved;
    }

    @Override
    public OptionalDouble averagePublicRating() {
        return media.values().stream()
                .map(title -> title.info().publicRating())
                .filter(Objects::nonNull)
                .filter(rating -> rating.voteCount() > 0)
                .mapToDouble(PublicRating::average)
                .average();
    }

    public int size() {
        return media.size();
    }
}
