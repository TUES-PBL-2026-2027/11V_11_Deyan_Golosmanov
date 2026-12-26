package bg.tues.sceneit.catalog;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * TMDB settings from application.yml; the API key comes from the TMDB_API_KEY environment variable.
 *
 * @param apiKey          TMDB v3 API key
 * @param baseUrl         root of the TMDB REST API
 * @param imageBaseUrl    prefix that turns a TMDB poster path into a full image URL
 * @param backdropBaseUrl the same for the wide pictures, which need a larger size
 */
@ConfigurationProperties("tmdb")
public record TmdbProperties(String apiKey, String baseUrl, String imageBaseUrl, String backdropBaseUrl) {
}
