package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.service.TitleService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * The page of one movie or show.
 */
@RestController
public class TitleController {

    private final TitleService titleService;

    public TitleController(TitleService titleService) {
        this.titleService = titleService;
    }

    @GetMapping("/api/titles/{type}/{tmdbId}")
    public TitleResponse findTitle(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                   @PathVariable MediaType type,
                                   @PathVariable int tmdbId) {
        return TitleResponse.from(titleService.findTitle(currentUser.user().id(), new MediaKey(tmdbId, type)));
    }
}
