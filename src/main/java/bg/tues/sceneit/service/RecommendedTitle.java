package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.Media;

import java.util.List;

/**
 * A recommended title with everything needed to show it. The engine itself works without posters and years.
 *
 * @param score   how well the title fits the user, from 0 to 1
 * @param reasons why it is recommended, in simple words
 */
public record RecommendedTitle(Media media, double score, List<String> reasons) {

    public RecommendedTitle {
        reasons = List.copyOf(reasons);
    }
}
