package bg.tues.sceneit.recommendation;

import bg.tues.sceneit.domain.Genre;
import bg.tues.sceneit.domain.MediaKey;
import bg.tues.sceneit.domain.Rating;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
        if (context.userRatings().isEmpty() || candidate.genres().isEmpty()) {
            return Optional.empty();
        }

        double overallAverage = averageRating(context.userRatings().values());
        List<GenreAffinity> affinities = computeAffinities(candidate.genres(), context, overallAverage);
        double normalizedScore = normalizeScore(averageOffset(affinities));
        return Optional.of(new Signal(normalizedScore, ScoringConstants.GENRE_WEIGHT, buildReasons(affinities)));
    }

    private List<GenreAffinity> computeAffinities(
            Set<Genre> candidateGenres, RecommendationContext context, double overallAverage) {
        List<GenreAffinity> affinities = new ArrayList<>();
        for (Genre genre : candidateGenres) {
            genreAffinity(genre, context, overallAverage).ifPresent(affinities::add);
        }
        return affinities;
    }

    private Optional<GenreAffinity> genreAffinity(
            Genre genre, RecommendationContext context, double overallAverage) {
        List<Rating> genreRatings = ratingsForGenre(genre, context);
        if (genreRatings.isEmpty()) {
            return Optional.empty();
        }

        double genreAverage = averageRating(genreRatings);
        double offset = (genreAverage - overallAverage)
                * genreRatings.size() / (genreRatings.size() + ScoringConstants.GENRE_PRIOR_RATINGS);
        return Optional.of(new GenreAffinity(genre, offset));
    }

    private List<Rating> ratingsForGenre(Genre genre, RecommendationContext context) {
        List<Rating> matched = new ArrayList<>();
        for (Map.Entry<MediaKey, Rating> entry : context.userRatings().entrySet()) {
            Set<Genre> mediaGenres = context.genresByMedia().get(entry.getKey());
            if (hasGenre(mediaGenres, genre)) {
                matched.add(entry.getValue());
            }
        }
        return matched;
    }

    private boolean hasGenre(Set<Genre> genres, Genre target) {
        return genres != null && genres.stream().anyMatch(genre -> genre.tmdbId() == target.tmdbId());
    }

    private double averageRating(Collection<Rating> ratings) {
        double sum = 0.0;
        for (Rating rating : ratings) {
            sum += rating.value();
        }
        return sum / ratings.size();
    }

    // Genres the user never rated are neutral. Leaving the signal out instead would lift such titles above titles in a
    // genre the user loves, because their score would then be only the higher public one.
    private double averageOffset(List<GenreAffinity> affinities) {
        if (affinities.isEmpty()) {
            return ScoringConstants.GENRE_NEUTRAL_OFFSET;
        }
        double sum = 0.0;
        for (GenreAffinity affinity : affinities) {
            sum += affinity.offset();
        }
        return sum / affinities.size();
    }

    private double normalizeScore(double averageOffset) {
        return Math.clamp(
                ScoringConstants.GENRE_NEUTRAL_SCORE + averageOffset / ScoringConstants.GENRE_OFFSET_SCALE,
                ScoringConstants.MIN_SCORE,
                ScoringConstants.MAX_SCORE);
    }

    private List<String> buildReasons(List<GenreAffinity> affinities) {
        List<String> likedGenres = affinities.stream()
                .filter(affinity -> affinity.offset() > ScoringConstants.GENRE_REASON_MIN_OFFSET)
                .sorted(BY_OFFSET_DESCENDING)
                .map(affinity -> affinity.genre().name())
                .toList();
        return likedGenres.isEmpty() ? List.of() : List.of("you rate " + joinNames(likedGenres) + " highly");
    }

    private String joinNames(List<String> names) {
        int last = names.size() - 1;
        return last == 0
                ? names.getFirst()
                : String.join(", ", names.subList(0, last)) + " and " + names.get(last);
    }

    private record GenreAffinity(Genre genre, double offset) {
    }
}
