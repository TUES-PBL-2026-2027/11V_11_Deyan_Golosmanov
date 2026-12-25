package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.Friendship;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.service.FriendshipService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/friends")
public class FriendController {

    private final FriendshipService friendshipService;

    public FriendController(FriendshipService friendshipService) {
        this.friendshipService = friendshipService;
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public FriendRequestResponse sendRequest(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                             @Valid @RequestBody SendFriendRequest request) {
        Friendship friendship = friendshipService.sendRequest(currentUser.user().profile(), request.username());
        return FriendRequestResponse.from(friendship);
    }

    @GetMapping("/requests/incoming")
    public List<FriendRequestResponse> listIncomingRequests(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return friendshipService.listIncomingRequests(currentUser.user().id()).stream()
                .map(FriendRequestResponse::from)
                .toList();
    }

    @GetMapping("/requests/outgoing")
    public List<FriendRequestResponse> listOutgoingRequests(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return friendshipService.listOutgoingRequests(currentUser.user().id()).stream()
                .map(FriendRequestResponse::from)
                .toList();
    }

    @PostMapping("/requests/{id}/accept")
    public FriendRequestResponse acceptRequest(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                               @PathVariable long id) {
        Friendship accepted = friendshipService.acceptRequest(currentUser.user().id(), id);
        return FriendRequestResponse.from(accepted);
    }

    @PostMapping("/requests/{id}/decline")
    public FriendRequestResponse declineRequest(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                                @PathVariable long id) {
        Friendship declined = friendshipService.declineRequest(currentUser.user().id(), id);
        return FriendRequestResponse.from(declined);
    }

    @GetMapping
    public List<FriendResponse> listFriends(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return friendshipService.listFriends(currentUser.user().id()).stream()
                .map(FriendResponse::from)
                .toList();
    }

    @DeleteMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@AuthenticationPrincipal AuthenticatedUser currentUser,
                             @PathVariable String username) {
        friendshipService.removeFriend(currentUser.user().id(), username);
    }
}
