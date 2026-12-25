package bg.tues.sceneit.persistence;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.Movie;
import bg.tues.sceneit.domain.PublicRating;
import bg.tues.sceneit.domain.Show;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Reads a title from any query that selects {@link #COLUMNS} from {@code media m}.
 */
class MediaRowMapper implements RowMapper<Media> {

    // The genres come back as two arrays in the same order, so a list of titles needs only one query.
    static final String COLUMNS = """
            m.id AS media_id, m.tmdb_id, m.media_type, m.title, m.release_year, m.poster_url,
            m.tmdb_vote_average, m.tmdb_vote_count, m.runtime_minutes, m.season_count,
            ARRAY(SELECT g.tmdb_genre_id FROM media_genres mg JOIN genres g ON g.id = mg.genre_id
                  WHERE mg.media_id = m.id ORDER BY g.tmdb_genre_id) AS genre_ids,
            ARRAY(SELECT g.name FROM media_genres mg JOIN genres g ON g.id = mg.genre_id
                  WHERE mg.media_id = m.id ORDER BY g.tmdb_genre_id) AS genre_names
            """;

    @Override
    public Media mapRow(ResultSet resultSet, int rowNumber) throws SQLException {
        long id = resultSet.getLong("media_id");
        int tmdbId = resultSet.getInt("tmdb_id");
        MediaInfo info = new MediaInfo(
                resultSet.getString("title"),
                resultSet.getObject("release_year", Integer.class),
                resultSet.getString("poster_url"),
                genres(resultSet),
                publicRating(resultSet));
        return switch (MediaType.valueOf(resultSet.getString("media_type"))) {
            case MOVIE -> new Movie(id, tmdbId, info, resultSet.getObject("runtime_minutes", Integer.class));
            case SHOW -> new Show(id, tmdbId, info, resultSet.getObject("season_count", Integer.class));
        };
    }

    private List<Genre> genres(ResultSet resultSet) throws SQLException {
        Integer[] ids = (Integer[]) toJavaArray(resultSet.getArray("genre_ids"));
        String[] names = (String[]) toJavaArray(resultSet.getArray("genre_names"));
        return IntStream.range(0, ids.length)
                .mapToObj(index -> new Genre(ids[index], names[index]))
                .toList();
    }

    private Object toJavaArray(Array array) throws SQLException {
        try {
            return array.getArray();
        } finally {
            array.free();
        }
    }

    private PublicRating publicRating(ResultSet resultSet) throws SQLException {
        BigDecimal average = resultSet.getBigDecimal("tmdb_vote_average");
        return average == null ? null : new PublicRating(average.doubleValue(), resultSet.getInt("tmdb_vote_count"));
    }
}
