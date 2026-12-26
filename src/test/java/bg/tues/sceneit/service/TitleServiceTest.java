package bg.tues.sceneit.service;

import bg.tues.sceneit.catalog.CatalogUnavailableException;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.support.FakeMediaCatalog;
import bg.tues.sceneit.support.InMemoryCommentRepository;
import bg.tues.sceneit.support.InMemoryFeedRepository;
import bg.tues.sceneit.support.SocialFixture;
import bg.tues.sceneit.support.TestMedia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TitleServiceTest {

    private static final Media DUNE = TestMedia.movie(1, "Dune");
    private static final Media SHOW_WITH_SAME_ID = TestMedia.show(1, "Severance");

    private SocialFixture social;
    private FakeMediaCatalog catalog;
    private TitleService service;
    private UserProfile deyan;
    private UserProfile ivan;

    @BeforeEach
    void setUp() {
        social = new SocialFixture();
        catalog = new FakeMediaCatalog(List.of(DUNE, SHOW_WITH_SAME_ID));
        service = new TitleService(catalog, social.logs,
                new InMemoryFeedRepository(social.logs, new InMemoryCommentRepository()), social.friendshipService);
        deyan = social.addUser("deyan");
        ivan = social.addUser("ivan");
        social.befriend(deyan, ivan);
    }

    @Test
    void titleComesWithOwnLogAndFriendsLogs() {
        WatchLog ownLog = social.watched(deyan, DUNE, 9);
        WatchLog ivansLog = social.watched(ivan, DUNE, 7);

        TitleOverview title = service.findTitle(deyan.id(), DUNE.key());

        assertThat(title.details().overview()).isEqualTo("About Dune");
        assertThat(title.ownLog().id()).isEqualTo(ownLog.id());
        assertThat(title.friendLogs()).extracting(entry -> entry.log().id()).containsExactly(ivansLog.id());
    }

    @Test
    void titleNobodyLoggedHasNoLogs() {
        TitleOverview title = service.findTitle(deyan.id(), DUNE.key());

        assertThat(title.ownLog()).isNull();
        assertThat(title.friendLogs()).isEmpty();
    }

    @Test
    void movieAndShowWithTheSameNumberAreNotMixedUp() {
        social.watched(deyan, SHOW_WITH_SAME_ID, 9);
        social.watched(ivan, SHOW_WITH_SAME_ID, 9);

        TitleOverview title = service.findTitle(deyan.id(), DUNE.key());

        assertThat(title.ownLog()).isNull();
        assertThat(title.friendLogs()).isEmpty();
    }

    @Test
    void logsOfStrangersAndFriendsWatchlistsStayPrivate() {
        social.watched(social.addUser("stranger"), DUNE, 9);
        social.wantsToWatch(ivan, DUNE);

        assertThat(service.findTitle(deyan.id(), DUNE.key()).friendLogs()).isEmpty();
    }

    @Test
    void unknownTitleIsNotFound() {
        assertThatThrownBy(() -> service.findTitle(deyan.id(), new MediaKey(404, MediaType.MOVIE)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void catalogOutageIsReported() {
        catalog.goDown();

        assertThatThrownBy(() -> service.findTitle(deyan.id(), DUNE.key()))
                .isInstanceOf(CatalogUnavailableException.class);
    }
}
