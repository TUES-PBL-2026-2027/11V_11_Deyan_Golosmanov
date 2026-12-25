package bg.tues.sceneit.catalog;

import java.util.List;

/**
 * TMDB's /genre/{movie|tv}/list JSON.
 */
record TmdbGenreList(List<TmdbGenre> genres) {
}
