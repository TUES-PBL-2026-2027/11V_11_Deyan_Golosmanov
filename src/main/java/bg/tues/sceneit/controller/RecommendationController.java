package bg.tues.sceneit.controller;

import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.service.RecommendationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public List<RecommendationResponse> recommend(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return recommendationService.recommendFor(currentUser.user().id()).stream()
                .map(RecommendationResponse::from)
                .toList();
    }
}
