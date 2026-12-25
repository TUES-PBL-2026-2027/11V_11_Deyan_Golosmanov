package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.FeedEntry;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.service.FeedService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * What the logged-in user's friends have watched, for all friends together or for one of them.
 */
@RestController
public class FeedController {

    private static final String FIRST_PAGE = "0";

    private final FeedService feedService;

    public FeedController(FeedService feedService) {
        this.feedService = feedService;
    }

    @GetMapping("/api/feed")
    public List<FeedEntryResponse> findFeed(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                            @RequestParam(defaultValue = FIRST_PAGE) int page) {
        return toResponses(feedService.findFeed(currentUser.user().id(), page));
    }

    @GetMapping("/api/friends/{username}/logs")
    public List<FeedEntryResponse> findFriendHistory(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                                     @PathVariable String username,
                                                     @RequestParam(defaultValue = FIRST_PAGE) int page) {
        return toResponses(feedService.findFriendHistory(currentUser.user().id(), username, page));
    }

    private List<FeedEntryResponse> toResponses(List<FeedEntry> entries) {
        return entries.stream().map(FeedEntryResponse::from).toList();
    }
}
