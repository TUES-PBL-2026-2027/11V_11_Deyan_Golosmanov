package bg.tues.sceneit.catalog;

import java.util.List;

/**
 * TMDB's /genre/{movie|tv}/list JSON. Search results only carry genre ids, so names are looked up here.
 */
record TmdbGenreList(List<Genre> genres) {

    record Genre(int id, String name) {
    }
}
