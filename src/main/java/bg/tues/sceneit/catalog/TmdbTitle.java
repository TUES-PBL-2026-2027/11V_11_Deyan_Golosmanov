package bg.tues.sceneit.catalog;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The parts of a TMDB title that SceneIt reads. TMDB's own format stays inside this package.
 * <p>
 * Movies use {@code title} and {@code release_date}; shows use {@code name} and {@code first_air_date}. Lists carry
 * only {@code genre_ids}, while the details of one title carry full {@code genres} and its length.
 */
record TmdbTitle(int id,
                 @JsonProperty("media_type") String mediaType,
                 String title,
                 String name,
                 @JsonProperty("release_date") String releaseDate,
                 @JsonProperty("first_air_date") String firstAirDate,
                 @JsonProperty("poster_path") String posterPath,
                 @JsonProperty("backdrop_path") String backdropPath,
                 String overview,
                 @JsonProperty("genre_ids") List<Integer> genreIds,
                 List<TmdbGenre> genres,
                 @JsonProperty("vote_average") Double voteAverage,
                 @JsonProperty("vote_count") Integer voteCount,
                 Integer runtime,
                 @JsonProperty("number_of_seasons") Integer numberOfSeasons) {
}
