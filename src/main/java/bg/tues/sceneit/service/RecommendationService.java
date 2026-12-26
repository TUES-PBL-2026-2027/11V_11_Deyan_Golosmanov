package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.Media;
import bg.tues.sceneit.domain.MediaInfo;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Rating;
import bg.tues.sceneit.domain.UserProfile;
import bg.tues.sceneit.domain.WatchLog;
import bg.tues.sceneit.recommendation.Candidate;
import bg.tues.sceneit.recommendation.FriendRatings;
import bg.tues.sceneit.recommendation.Recommendation;
import bg.tues.sceneit.recommendation.RecommendationContext;
import bg.tues.sceneit.recommendation.RecommendationEngine;
import bg.tues.sceneit.repository.WatchLogRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Collects the real data that the {@link RecommendationEngine} needs and runs it for one user.
 */
@Service
public class RecommendationService {

    static final int MAX_RESULTS = 20;

    private final FriendshipService friendshipService;
    private final WatchLogRepository watchLogRepository;
    private final CatalogSuggestions catalogSuggestions;
    private final RecommendationEngine recommendationEngine;

    public RecommendationService(FriendshipService friendshipService,
                                 WatchLogRepository watchLogRepository,
                                 CatalogSuggestions catalogSuggestions,
                                 RecommendationEngine recommendationEngine) {
        this.friendshipService = friendshipService;
        this.watchLogRepository = watchLogRepository;
        this.catalogSuggestions = catalogSuggestions;
        this.recommendationEngine = recommendationEngine;
    }

    /**
     * The best titles for the user that they have not logged yet, best first.
     */
    public List<RecommendedTitle> recommendFor(long userId) {
        List<UserProfile> friends = friendshipService.findFriends(userId);
        Map<Long, List<WatchLog>> logsByUser = findLogsByUser(userId, friends);
        List<WatchLog> ownLogs = logsByUser.getOrDefault(userId, List.of());

        Map<MediaKey, Media> titles = findTitles(friends, logsByUser, ratedOnly(ownLogs));
        List<Candidate> candidates = titles.values().stream().map(this::toCandidate).toList();
        RecommendationContext context = buildContext(ownLogs, friends, logsByUser);
        return recommendationEngine.recommend(candidates, context).stream()
                .limit(MAX_RESULTS)
                .map(recommendation -> toRecommendedTitle(recommendation, titles))
                .toList();
    }

    // One query for the user and all friends together, instead of one per friend.
    private Map<Long, List<WatchLog>> findLogsByUser(long userId, List<UserProfile> friends) {
        List<Long> userIds = Stream.concat(Stream.of(userId), friends.stream().map(UserProfile::id)).toList();
        return watchLogRepository.findByUserIds(userIds).stream().collect(Collectors.groupingBy(WatchLog::userId));
    }

    // Several friends and TMDB can suggest the same title, so only the first one is kept.
    private Map<MediaKey, Media> findTitles(List<UserProfile> friends,
                                            Map<Long, List<WatchLog>> logsByUser,
                                            List<WatchLog> ownRatedLogs) {
        Stream<Media> ratedByFriends = friends.stream()
                .flatMap(friend -> ratedOnly(logsOf(friend, logsByUser)).stream())
                .map(WatchLog::media);
        return Stream.concat(ratedByFriends, catalogSuggestions.findFor(ownRatedLogs).stream())
                .collect(Collectors.toMap(Media::key, Function.identity(), (first, duplicate) -> first));
    }

    private RecommendationContext buildContext(List<WatchLog> ownLogs,
                                               List<UserProfile> friends,
                                               Map<Long, List<WatchLog>> logsByUser) {
        Set<MediaKey> logged = ownLogs.stream().map(log -> log.media().key()).collect(Collectors.toSet());
        List<FriendRatings> friendRatings = friends.stream()
                .map(friend -> new FriendRatings(friend.username(), ratingsByTitle(logsOf(friend, logsByUser))))
                .toList();
        Map<MediaKey, Set<Genre>> genresByTitle = ownLogs.stream()
                .collect(Collectors.toMap(log -> log.media().key(), log -> Set.copyOf(log.media().info().genres())));
        return new RecommendationContext(ratingsByTitle(ownLogs), logged, friendRatings, genresByTitle);
    }

    private RecommendedTitle toRecommendedTitle(Recommendation recommendation, Map<MediaKey, Media> titles) {
        return new RecommendedTitle(
                titles.get(recommendation.key()), recommendation.score(), recommendation.reasons());
    }

    private Candidate toCandidate(Media media) {
        MediaInfo info = media.info();
        return new Candidate(media.key(), info.title(), Set.copyOf(info.genres()), info.publicRating());
    }

    private Map<MediaKey, Rating> ratingsByTitle(List<WatchLog> logs) {
        return ratedOnly(logs).stream()
                .collect(Collectors.toMap(log -> log.media().key(), log -> log.entry().rating()));
    }

    private List<WatchLog> ratedOnly(List<WatchLog> logs) {
        return logs.stream().filter(log -> log.entry().rating() != null).toList();
    }

    private List<WatchLog> logsOf(UserProfile user, Map<Long, List<WatchLog>> logsByUser) {
        return logsByUser.getOrDefault(user.id(), List.of());
    }
}
