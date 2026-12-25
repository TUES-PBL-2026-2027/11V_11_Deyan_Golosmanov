package bg.tues.sceneit.catalog;

import java.util.List;

/**
 * TMDB's JSON for every request that returns several titles.
 */
record TmdbTitleList(List<TmdbTitle> results) {
}
