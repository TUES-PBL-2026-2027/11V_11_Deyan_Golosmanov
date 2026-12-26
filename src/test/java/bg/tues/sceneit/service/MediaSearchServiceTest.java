package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.support.FakeMediaCatalog;
import bg.tues.sceneit.support.TestMedia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MediaSearchServiceTest {

    private static final Media INCEPTION = TestMedia.movie(27205, "Inception");
    private static final Media BREAKING_BAD = TestMedia.show(1396, "Breaking Bad");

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
    void searchReplacesInvisibleCharactersWithSpaces() {
        service.search("breaking\u0000\tbad\n");

        assertThat(catalog.receivedQueries()).containsExactly("breaking bad");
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
