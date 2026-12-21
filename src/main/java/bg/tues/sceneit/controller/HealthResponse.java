package bg.tues.sceneit.controller;

/**
 * Body returned by the health endpoint.
 */
public record HealthResponse(String status, String app) {
}
