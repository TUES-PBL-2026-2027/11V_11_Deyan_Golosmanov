package bg.tues.sceneit.service;

import bg.tues.sceneit.catalog.MediaCatalog;
import bg.tues.sceneit.domain.DomainRuleException;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.WatchEntry;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.repository.MediaRepository;
import bg.tues.sceneit.repository.WatchLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Lets users keep a history of what they watched and a list of what they want to watch.
 */
@Service
public class WatchLogService {

    private static final String LOG_NOT_FOUND = "Log not found";
    private static final String TITLE_NOT_FOUND = "Title not found";
    // The oldest surviving film was shot in October 1888, so nobody can have watched anything earlier.
    private static final LocalDate FIRST_FILM_DATE = LocalDate.of(1888, 10, 14);
    // The server clock is UTC, and east of it the user's calendar can already show the next day.
    private static final int TIME_ZONE_TOLERANCE_DAYS = 1;

    private final WatchLogRepository watchLogRepository;
    private final MediaRepository mediaRepository;
    private final MediaCatalog mediaCatalog;
    private final TransactionOperations transactions;
    private final Clock clock;

    public WatchLogService(WatchLogRepository watchLogRepository,
                           MediaRepository mediaRepository,
                           MediaCatalog mediaCatalog,
                           TransactionOperations transactions,
                           Clock clock) {
        this.watchLogRepository = watchLogRepository;
        this.mediaRepository = mediaRepository;
        this.mediaCatalog = mediaCatalog;
        this.transactions = transactions;
        this.clock = clock;
    }

    /**
     * Logs a title for the user. If the user already logged it, that log gets the new entry.
     *
     * @throws NotFoundException if neither the database nor the catalog knows the title
     */
    public WatchLog logTitle(long userId, MediaKey key, WatchEntry entry) {
        rejectImpossibleDate(entry);
        // The catalog call stays outside the transaction so a slow catalog does not hold a database connection.
        Media media = mediaRepository.findByKey(key)
                .or(() -> mediaCatalog.find(key))
                .orElseThrow(() -> new NotFoundException(TITLE_NOT_FOUND));
        return transactions.execute(status ->
                watchLogRepository.save(WatchLog.unsaved(userId, saveIfNew(media), entry)));
    }

    /**
     * The user's own logs, most recently updated first.
     */
    public List<WatchLog> findOwnLogs(long userId) {
        return watchLogRepository.findByUserIds(List.of(userId));
    }

    /**
     * @throws NotFoundException if there is no such log or it belongs to someone else
     */
    public WatchLog editLog(long userId, long logId, WatchEntry newEntry) {
        rejectImpossibleDate(newEntry);
        WatchLog log = findOwnLog(userId, logId);
        log.changeEntry(newEntry);
        return watchLogRepository.save(log);
    }

    /**
     * @throws NotFoundException if there is no such log or it belongs to someone else
     */
    public void deleteLog(long userId, long logId) {
        findOwnLog(userId, logId);
        watchLogRepository.deleteById(logId);
    }

    private Media saveIfNew(Media media) {
        return media.id() == null ? mediaRepository.save(media) : media;
    }

    private WatchLog findOwnLog(long userId, long logId) {
        return watchLogRepository.findById(logId)
                .filter(log -> log.isOwnedBy(userId))
                .orElseThrow(() -> new NotFoundException(LOG_NOT_FOUND));
    }

    private void rejectImpossibleDate(WatchEntry entry) {
        LocalDate watchedAt = entry.watchedAt();
        if (watchedAt == null) {
            return;
        }
        if (watchedAt.isAfter(LocalDate.now(clock).plusDays(TIME_ZONE_TOLERANCE_DAYS))) {
            throw new DomainRuleException("Watched date cannot be in the future");
        }
        if (watchedAt.isBefore(FIRST_FILM_DATE)) {
            throw new DomainRuleException("Watched date cannot be before the first film");
        }
    }
}
