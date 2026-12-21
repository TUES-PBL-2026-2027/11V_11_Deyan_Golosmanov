package bg.tues.sceneit.catalog;

/**
 * Thrown when the external catalog cannot answer, for example because it is down or rejects the API key.
 */
public class CatalogUnavailableException extends RuntimeException {

    public CatalogUnavailableException(Throwable cause) {
        super("The movie catalog is unavailable right now", cause);
    }
}
