package bg.tues.sceneit.controller;

import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.security.AuthenticatedUser;
import bg.tues.sceneit.service.WatchLogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The logged-in user's own watch logs.
 */
@RestController
@RequestMapping("/api/logs")
public class WatchLogController {

    private final WatchLogService watchLogService;

    public WatchLogController(WatchLogService watchLogService) {
        this.watchLogService = watchLogService;
    }

    // 200 and not 201, because logging a title again updates the existing log.
    @PostMapping
    public WatchLogResponse logTitle(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                     @Valid @RequestBody LogTitleRequest request) {
        WatchLog log = watchLogService.logTitle(currentUser.user().id(), request.toKey(), request.toEntry());
        return WatchLogResponse.from(log);
    }

    @GetMapping
    public List<WatchLogResponse> findOwnLogs(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return watchLogService.findOwnLogs(currentUser.user().id()).stream()
                .map(WatchLogResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    public WatchLogResponse editLog(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                    @PathVariable long id,
                                    @Valid @RequestBody WatchEntryRequest request) {
        return WatchLogResponse.from(watchLogService.editLog(currentUser.user().id(), id, request.toEntry()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLog(@AuthenticationPrincipal AuthenticatedUser currentUser, @PathVariable long id) {
        watchLogService.deleteLog(currentUser.user().id(), id);
    }
}
