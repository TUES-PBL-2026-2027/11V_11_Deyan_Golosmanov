package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.MediaSummary;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.support.FakeMediaCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MediaSearchServiceTest {

    private static final MediaSummary INCEPTION =
            new MediaSummary(27205, MediaType.MOVIE, "Inception", 2010, null, List.of("Action"));
    private static final MediaSummary BREAKING_BAD =
            new MediaSummary(1396, MediaType.SHOW, "Breaking Bad", 2008, null, List.of("Drama"));

    private FakeMediaCatalog catalog;
    private MediaSearchService service;

    @BeforeEach
    void setUp() {
        catalog = new FakeMediaCatalog(List.of(INCEPTION, BREAKING_BAD));
        service = new MediaSearchService(catalog);
    }

    @Test
    void searchReturnsMatchingTitles() {
        assertThat(service.search("incep")).containsExactly(INCEPTION);
    }

    @Test
    void searchReturnsEmptyListWhenNothingMatches() {
        assertThat(service.search("zzzz")).isEmpty();
    }

    @Test
    void searchTrimsQueryBeforeAskingCatalog() {
        service.search("  breaking  ");

        assertThat(catalog.receivedQueries()).containsExactly("breaking");
    }

    @Test
    void searchRejectsTooShortQuery() {
        String tooShort = "a".repeat(MediaSearchService.QUERY_MIN_LENGTH - 1);

        assertThatThrownBy(() -> service.search(tooShort)).isInstanceOf(InvalidSearchQueryException.class);
        assertThat(catalog.receivedQueries()).isEmpty();
    }

    @Test
    void searchRejectsBlankQuery() {
        assertThatThrownBy(() -> service.search("    ")).isInstanceOf(InvalidSearchQueryException.class);
    }

    @Test
    void searchRejectsMissingQuery() {
        assertThatThrownBy(() -> service.search(null)).isInstanceOf(InvalidSearchQueryException.class);
    }

    @Test
    void searchRejectsTooLongQuery() {
        String tooLong = "a".repeat(MediaSearchService.QUERY_MAX_LENGTH + 1);

        assertThatThrownBy(() -> service.search(tooLong)).isInstanceOf(InvalidSearchQueryException.class);
    }
}
