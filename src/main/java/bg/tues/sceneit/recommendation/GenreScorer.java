package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Rating;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Scores a candidate by how much higher or lower the user rates its genres compared to their own average.
 */
@Component
@Order(ScoringConstants.GENRE_SCORER_ORDER)
public class GenreScorer implements Scorer {

    private static final Comparator<GenreAffinity> BY_OFFSET_DESCENDING = Comparator
            .comparingDouble(GenreAffinity::offset).reversed()
            .thenComparing(affinity -> affinity.genre().name())
            .thenComparingInt(affinity -> affinity.genre().tmdbId());

    @Override
    public Optional<Signal> score(Candidate candidate, RecommendationContext context) {
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(context, "context");

        Map<MediaKey, Rating> userRatings = context.userRatings();
        if (userRatings.isEmpty() || candidate.genres().isEmpty()) {
            return Optional.empty();
        }

        long overallSum = 0;
        for (Rating rating : userRatings.values()) {
            overallSum += rating.value();
        }
        int overallCount = userRatings.size();
        double overallAverage = (double) overallSum / overallCount;

        List<GenreAffinity> affinities = computeGenreAffinities(
                candidate.genres(), userRatings, context.genresByMedia(), overallSum, overallCount, overallAverage);
        if (affinities.isEmpty()) {
            return Optional.empty();
        }

        double totalOffset = 0.0;
        for (GenreAffinity affinity : affinities) {
            totalOffset += affinity.offset();
        }
        double averageOffset = totalOffset / affinities.size();
        double normalizedScore = Math.clamp(
                ScoringConstants.GENRE_NEUTRAL_SCORE + averageOffset / ScoringConstants.GENRE_OFFSET_SCALE,
                ScoringConstants.MIN_SCORE,
                ScoringConstants.MAX_SCORE);

        List<String> reasons = affinities.stream()
                .filter(GenreAffinity::aboveAverage)
                .sorted(BY_OFFSET_DESCENDING)
                .map(affinity -> "you rate " + affinity.genre().name() + " highly")
                .toList();

        return Optional.of(new Signal(normalizedScore, ScoringConstants.GENRE_WEIGHT, reasons));
    }

    private List<GenreAffinity> computeGenreAffinities(
            Set<Genre> candidateGenres,
            Map<MediaKey, Rating> userRatings,
            Map<MediaKey, Set<Genre>> genresByMedia,
            long overallSum,
            int overallCount,
            double overallAverage) {
        List<GenreAffinity> affinities = new ArrayList<>();
        for (Genre genre : candidateGenres) {
            long genreSum = 0;
            int genreCount = 0;
            for (Map.Entry<MediaKey, Rating> entry : userRatings.entrySet()) {
                Set<Genre> mediaGenres = genresByMedia.get(entry.getKey());
                if (mediaGenres != null && containsGenre(mediaGenres, genre)) {
                    genreSum += entry.getValue().value();
                    genreCount++;
                }
            }
            if (genreCount > 0) {
                double genreAverage = (double) genreSum / genreCount;
                double offset = (genreAverage - overallAverage)
                        * genreCount / (genreCount + ScoringConstants.GENRE_PRIOR_RATINGS);
                // Integer cross-multiplication avoids emitting a reason from floating-point rounding noise.
                boolean aboveAverage = genreSum * overallCount > overallSum * genreCount;
                affinities.add(new GenreAffinity(genre, offset, aboveAverage));
            }
        }
        return affinities;
    }

    private boolean containsGenre(Set<Genre> genres, Genre target) {
        for (Genre genre : genres) {
            if (genre.tmdbId() == target.tmdbId()) {
                return true;
            }
        }
        return false;
    }

    private record GenreAffinity(Genre genre, double offset, boolean aboveAverage) {
    }
}
