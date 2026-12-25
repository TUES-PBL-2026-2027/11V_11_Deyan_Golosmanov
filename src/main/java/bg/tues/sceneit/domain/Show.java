package bg.tues.sceneit.domain;

public final class Show extends Media {

    private final Integer seasonCount;

    /**
     * @param seasonCount number of seasons, or {@code null} if unknown
     */
    public Show(Long id, int tmdbId, MediaInfo info, Integer seasonCount) {
        super(id, new MediaKey(tmdbId, MediaType.SHOW), info);
        this.seasonCount = requirePositiveOrNull(seasonCount, "Season count");
    }

    public Integer seasonCount() {
        return seasonCount;
    }

    @Override
    public String describeLength() {
        if (seasonCount == null) {
            return UNKNOWN_LENGTH;
        }
        return seasonCount == 1 ? "1 season" : seasonCount + " seasons";
    }
}
