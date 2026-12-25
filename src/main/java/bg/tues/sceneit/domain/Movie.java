package bg.tues.sceneit.domain;

public final class Movie extends Media {

    private static final int MINUTES_PER_HOUR = 60;

    private final Integer runtimeMinutes;

    /**
     * @param runtimeMinutes running time, or {@code null} if unknown
     */
    public Movie(Long id, int tmdbId, MediaInfo info, Integer runtimeMinutes) {
        super(id, new MediaKey(tmdbId, MediaType.MOVIE), info);
        this.runtimeMinutes = requirePositiveOrNull(runtimeMinutes, "Runtime");
    }

    public Integer runtimeMinutes() {
        return runtimeMinutes;
    }

    @Override
    public String describeLength() {
        if (runtimeMinutes == null) {
            return UNKNOWN_LENGTH;
        }
        int hours = runtimeMinutes / MINUTES_PER_HOUR;
        int minutes = runtimeMinutes % MINUTES_PER_HOUR;
        return hours == 0 ? minutes + "m" : hours + "h " + minutes + "m";
    }
}
