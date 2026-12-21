package bg.tues.sceneit.controller;

/**
 * JSON body returned for every failed request: {"error": "..."}.
 */
public record ApiError(String error) {
}
