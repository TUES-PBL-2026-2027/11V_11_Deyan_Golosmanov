package bg.tues.sceneit.service;

import bg.tues.sceneit.catalog.CatalogUnavailableException;
import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.MediaType;
import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.domain.WatchStatus;
import bg.tues.sceneit.support.FakeMediaCatalog;
import bg.tues.sceneit.support.InMemoryMediaRepository;
import bg.tues.sceneit.support.InMemoryWatchLogRepository;
import bg.tues.sceneit.support.TestMedia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WatchLogServiceTest {

    private static final long USER_ID = 1;
    private static final long OTHER_USER_ID = 2;
    private static final long MISSING_LOG_ID = 99;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC);
    private static final Media INCEPTION = TestMedia.movie(27205, "Inception");
    private static final Media BREAKING_BAD = TestMedia.show(1396, "Breaking Bad");
    private static final WatchEntry WATCHLIST = new WatchEntry(WatchStatus.WATCHLIST, null, null, null);
    private static final WatchEntry WATCHED = new WatchEntry(WatchStatus.WATCHED, new Rating(9), TODAY, "Great");

    private FakeMediaCatalog catalog;
    private InMemoryMediaRepository mediaRepository;
    private InMemoryWatchLogRepository watchLogRepository;
    private WatchLogService service;

    @BeforeEach
    void setUp() {
        catalog = new FakeMediaCatalog(List.of(INCEPTION, BREAKING_BAD));
        mediaRepository = new InMemoryMediaRepository();
        watchLogRepository = new InMemoryWatchLogRepository();
        service = new WatchLogService(watchLogRepository, mediaRepository, catalog,
                TransactionOperations.withoutTransaction(), CLOCK);
    }

    @Test
    void firstLogSavesTitleAndEntry() {
        WatchLog log = service.logTitle(USER_ID, INCEPTION.key(), WATCHED);

        assertThat(log.id()).isNotNull();
        assertThat(log.entry()).isEqualTo(WATCHED);
        assertThat(log.media().id()).isNotNull();
        assertThat(mediaRepository.findByKey(INCEPTION.key())).isPresent();
    }

    @Test
    void secondLogOfSameTitleUpdatesTheFirst() {
        WatchLog first = service.logTitle(USER_ID, INCEPTION.key(), WATCHED);
        WatchEntry changed = new WatchEntry(WatchStatus.WATCHED, new Rating(5), TODAY, null);

        WatchLog second = service.logTitle(USER_ID, INCEPTION.key(), changed);

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.updatedAt()).isAfter(first.updatedAt());
        assertThat(service.findOwnLogs(USER_ID)).extracting(WatchLog::entry).containsExactly(changed);
    }

    @Test
    void storedTitleIsReusedWithoutAskingTheCatalog() {
        service.logTitle(USER_ID, INCEPTION.key(), WATCHED);
        service.logTitle(OTHER_USER_ID, INCEPTION.key(), WATCHED);

        assertThat(catalog.requestedKeys()).containsExactly(INCEPTION.key());
        assertThat(mediaRepository.size()).isEqualTo(1);
    }

    @Test
    void watchlistTitleCanBeLoggedAsWatched() {
        WatchLog planned = service.logTitle(USER_ID, INCEPTION.key(), WATCHLIST);

        WatchLog watched = service.logTitle(USER_ID, INCEPTION.key(), WATCHED);

        assertThat(watched.id()).isEqualTo(planned.id());
        assertThat(watched.entry()).isEqualTo(WATCHED);
    }

    @Test
    void unknownTitleIsNotFound() {
        MediaKey unknown = new MediaKey(1, MediaType.MOVIE);

        assertThatThrownBy(() -> service.logTitle(USER_ID, unknown, WATCHED)).isInstanceOf(NotFoundException.class);
        assertThat(service.findOwnLogs(USER_ID)).isEmpty();
    }

    @Test
    void newTitleCannotBeLoggedWhileCatalogIsDownButStoredTitleCan() {
        service.logTitle(USER_ID, INCEPTION.key(), WATCHED);
        catalog.goDown();

        assertThat(service.logTitle(OTHER_USER_ID, INCEPTION.key(), WATCHED).id()).isNotNull();
        assertThatThrownBy(() -> service.logTitle(USER_ID, BREAKING_BAD.key(), WATCHED))
                .isInstanceOf(CatalogUnavailableException.class);
    }

    @Test
    void futureWatchedDateIsRejected() {
        WatchEntry future = new WatchEntry(WatchStatus.WATCHED, null, TODAY.plusDays(2), null);

        assertThatThrownBy(() -> service.logTitle(USER_ID, INCEPTION.key(), future))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void watchedDateBeforeTheFirstFilmIsRejected() {
        WatchEntry tooOld = new WatchEntry(WatchStatus.WATCHED, null, LocalDate.of(1888, 10, 13), null);

        assertThatThrownBy(() -> service.logTitle(USER_ID, INCEPTION.key(), tooOld))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void tomorrowIsAcceptedForUsersAheadOfTheServerClock() {
        WatchEntry tomorrow = new WatchEntry(WatchStatus.WATCHED, null, TODAY.plusDays(1), null);

        assertThat(service.logTitle(USER_ID, INCEPTION.key(), tomorrow).entry()).isEqualTo(tomorrow);
    }

    @Test
    void ownLogsAreListedNewestFirstWithoutOtherUsersLogs() {
        service.logTitle(USER_ID, INCEPTION.key(), WATCHED);
        service.logTitle(USER_ID, BREAKING_BAD.key(), WATCHLIST);
        service.logTitle(OTHER_USER_ID, INCEPTION.key(), WATCHED);

        assertThat(service.findOwnLogs(USER_ID)).extracting(log -> log.media().key())
                .containsExactly(BREAKING_BAD.key(), INCEPTION.key());
    }

    @Test
    void editChangesOwnLog() {
        WatchLog log = service.logTitle(USER_ID, INCEPTION.key(), WATCHLIST);

        assertThat(service.editLog(USER_ID, log.id(), WATCHED).entry()).isEqualTo(WATCHED);
    }

    @Test
    void editRejectsFutureWatchedDate() {
        WatchLog log = service.logTitle(USER_ID, INCEPTION.key(), WATCHED);
        WatchEntry future = new WatchEntry(WatchStatus.WATCHED, null, TODAY.plusDays(2), null);

        assertThatThrownBy(() -> service.editLog(USER_ID, log.id(), future)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void editHidesSomeoneElsesLog() {
        WatchLog log = service.logTitle(OTHER_USER_ID, INCEPTION.key(), WATCHED);

        assertThatThrownBy(() -> service.editLog(USER_ID, log.id(), WATCHLIST)).isInstanceOf(NotFoundException.class);
        assertThat(service.findOwnLogs(OTHER_USER_ID)).extracting(WatchLog::entry).containsExactly(WATCHED);
    }

    @Test
    void deleteRemovesOwnLog() {
        WatchLog log = service.logTitle(USER_ID, INCEPTION.key(), WATCHED);

        service.deleteLog(USER_ID, log.id());

        assertThat(service.findOwnLogs(USER_ID)).isEmpty();
    }

    @Test
    void deleteHidesSomeoneElsesLog() {
        WatchLog log = service.logTitle(OTHER_USER_ID, INCEPTION.key(), WATCHED);

        assertThatThrownBy(() -> service.deleteLog(USER_ID, log.id())).isInstanceOf(NotFoundException.class);
        assertThat(service.findOwnLogs(OTHER_USER_ID)).hasSize(1);
    }

    @Test
    void deleteOfMissingLogIsNotFound() {
        assertThatThrownBy(() -> service.deleteLog(USER_ID, MISSING_LOG_ID)).isInstanceOf(NotFoundException.class);
    }
}
