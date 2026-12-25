package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Show;
import bg.tues.sceneit.repository.MediaRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Stores titles in the {@code media}, {@code genres} and {@code media_genres} tables.
 */
@Repository
public class JdbcMediaRepository implements MediaRepository {

    private static final String FIND_BY_KEY = "SELECT " + MediaRowMapper.COLUMNS + """
            FROM media m
            WHERE m.tmdb_id = :tmdbId AND m.media_type = :type
            """;
    // Two users may log the same new title at once, so the second insert turns into an update.
    private static final String SAVE_MEDIA = """
            INSERT INTO media (tmdb_id, media_type, title, release_year, poster_url,
                               tmdb_vote_average, tmdb_vote_count, runtime_minutes, season_count)
            VALUES (:tmdbId, :type, :title, :releaseYear, :posterUrl,
                    :voteAverage, :voteCount, :runtimeMinutes, :seasonCount)
            ON CONFLICT (tmdb_id, media_type) DO UPDATE
            SET title = EXCLUDED.title,
                release_year = EXCLUDED.release_year,
                poster_url = EXCLUDED.poster_url,
                tmdb_vote_average = EXCLUDED.tmdb_vote_average,
                tmdb_vote_count = EXCLUDED.tmdb_vote_count,
                runtime_minutes = EXCLUDED.runtime_minutes,
                season_count = EXCLUDED.season_count
            RETURNING id
            """;
    private static final String DELETE_MEDIA_GENRES = "DELETE FROM media_genres WHERE media_id = :mediaId";
    private static final String SAVE_MEDIA_GENRE = """
            WITH genre AS (
                INSERT INTO genres (tmdb_genre_id, name)
                VALUES (:genreId, :name)
                ON CONFLICT (tmdb_genre_id) DO UPDATE SET name = EXCLUDED.name
                RETURNING id
            )
            INSERT INTO media_genres (media_id, genre_id)
            SELECT :mediaId, id FROM genre
            """;
    private static final String AVERAGE_PUBLIC_RATING =
            "SELECT AVG(tmdb_vote_average)::float8 AS average FROM media WHERE tmdb_vote_count > 0";

    private static final MediaRowMapper MEDIA_ROW_MAPPER = new MediaRowMapper();

    private final JdbcClient jdbcClient;

    public JdbcMediaRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<Media> findByKey(MediaKey key) {
        return jdbcClient.sql(FIND_BY_KEY)
                .param("tmdbId", key.tmdbId())
                .param("type", key.type().name())
                .query(MEDIA_ROW_MAPPER)
                .optional();
    }

    @Override
    @Transactional
    public Media save(Media media) {
        long mediaId = saveMedia(media);
        replaceGenres(mediaId, media.info().genres());
        return findByKey(media.key()).orElseThrow();
    }

    @Override
    public OptionalDouble averagePublicRating() {
        Double average = jdbcClient.sql(AVERAGE_PUBLIC_RATING)
                .query((resultSet, rowNumber) -> resultSet.getObject("average", Double.class))
                .list()
                .getFirst();
        return average == null ? OptionalDouble.empty() : OptionalDouble.of(average);
    }

    private long saveMedia(Media media) {
        MediaInfo info = media.info();
        PublicRating publicRating = info.publicRating();
        return jdbcClient.sql(SAVE_MEDIA)
                .param("tmdbId", media.key().tmdbId())
                .param("type", media.key().type().name())
                .param("title", info.title())
                .param("releaseYear", info.releaseYear())
                .param("posterUrl", info.posterUrl())
                .param("voteAverage", publicRating == null ? null : publicRating.average())
                .param("voteCount", publicRating == null ? null : publicRating.voteCount())
                .param("runtimeMinutes", media instanceof Movie movie ? movie.runtimeMinutes() : null)
                .param("seasonCount", media instanceof Show show ? show.seasonCount() : null)
                .query(Long.class)
                .single();
    }

    private void replaceGenres(long mediaId, List<Genre> genres) {
        jdbcClient.sql(DELETE_MEDIA_GENRES).param("mediaId", mediaId).update();
        // A fixed order stops two transactions from locking the same genres in opposite order and deadlocking.
        genres.stream()
                .distinct()
                .sorted(Comparator.comparingInt(Genre::tmdbId))
                .forEach(genre -> saveMediaGenre(mediaId, genre));
    }

    private void saveMediaGenre(long mediaId, Genre genre) {
        jdbcClient.sql(SAVE_MEDIA_GENRE)
                .param("mediaId", mediaId)
                .param("genreId", genre.tmdbId())
                .param("name", genre.name())
                .update();
    }
}
