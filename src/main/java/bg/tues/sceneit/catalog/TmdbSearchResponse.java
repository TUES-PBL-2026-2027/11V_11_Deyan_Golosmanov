package bg.tues.sceneit.catalog;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The parts of TMDB's /search/multi JSON that SceneIt reads. TMDB's own format stays inside this package.
 */
record TmdbSearchResponse(List<Result> results) {

    /**
     * One hit. Movies use {@code title} and {@code release_date}; shows use {@code name} and {@code first_air_date}.
     */
    record Result(long id,
                  @JsonProperty("media_type") String mediaType,
                  String title,
                  String name,
                  @JsonProperty("release_date") String releaseDate,
                  @JsonProperty("first_air_date") String firstAirDate,
                  @JsonProperty("poster_path") String posterPath,
                  @JsonProperty("genre_ids") List<Integer> genreIds) {
    }
}
