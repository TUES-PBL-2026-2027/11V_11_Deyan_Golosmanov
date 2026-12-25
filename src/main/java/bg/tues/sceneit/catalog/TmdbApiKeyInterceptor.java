package bg.tues.sceneit.catalog;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.support.HttpRequestWrapper;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;

/**
 * Adds the API key to every TMDB request, so the calls themselves do not have to repeat it.
 */
class TmdbApiKeyInterceptor implements ClientHttpRequestInterceptor {

    private static final String API_KEY_PARAMETER = "api_key";

    private final String apiKey;

    TmdbApiKeyInterceptor(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        URI uriWithKey = UriComponentsBuilder.fromUri(request.getURI())
                .queryParam(API_KEY_PARAMETER, apiKey)
                // true: the address is already encoded, and encoding it again would turn "%20" into "%2520"
                .build(true)
                .toUri();
        HttpRequest requestWithKey = new HttpRequestWrapper(request) {
            @Override
            public URI getURI() {
                return uriWithKey;
            }
        };
        return execution.execute(requestWithKey, body);
    }
}
