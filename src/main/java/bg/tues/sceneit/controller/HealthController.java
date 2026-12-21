package bg.tues.sceneit.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight check that confirms the API is up, without touching the database.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private static final String STATUS_OK = "ok";
    private static final String APP_NAME = "SceneIt";

    @GetMapping
    public HealthResponse health() {
        return new HealthResponse(STATUS_OK, APP_NAME);
    }
}
