package bg.tues.sceneit.support;

import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.repository.WatchLogRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps watch logs in a map so service tests run without a database. Every save happens one second after the last.
 */
public class InMemoryWatchLogRepository implements WatchLogRepository {

    private final Map<Long, WatchLog> logs = new LinkedHashMap<>();
    private Instant now = Instant.parse("2026-12-25T10:00:00Z");
    private long lastId;

    @Override
    public WatchLog save(WatchLog log) {
        now = now.plusSeconds(1);
        WatchLog saved = findByUserAndTitle(log)
                .map(existing -> stored(existing.id(), log, existing.createdAt()))
                .orElseGet(() -> stored(++lastId, log, now));
        logs.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<WatchLog> findById(long id) {
        return Optional.ofNullable(logs.get(id));
    }

    @Override
    public List<WatchLog> findByUserIds(Collection<Long> userIds) {
        return logs.values().stream()
                .filter(log -> userIds.contains(log.userId()))
                .sorted(Comparator.comparing(WatchLog::updatedAt).reversed())
                .toList();
    }

    @Override
    public void deleteById(long id) {
        logs.remove(id);
    }

    private WatchLog stored(long id, WatchLog log, Instant createdAt) {
        return new WatchLog(id, log.userId(), log.media(), log.entry(), createdAt, now);
    }

    private Optional<WatchLog> findByUserAndTitle(WatchLog log) {
        return logs.values().stream()
                .filter(existing -> existing.isOwnedBy(log.userId()))
                .filter(existing -> existing.media().key().equals(log.media().key()))
                .findFirst();
    }
}
