package bg.tues.sceneit.controller;

import bg.tues.sceneit.service.MediaSearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final MediaSearchService mediaSearchService;

    public SearchController(MediaSearchService mediaSearchService) {
        this.mediaSearchService = mediaSearchService;
    }

    @GetMapping
    public List<MediaSummaryResponse> search(@RequestParam String query) {
        return mediaSearchService.search(query).stream()
                .map(MediaSummaryResponse::from)
                .toList();
    }
}
