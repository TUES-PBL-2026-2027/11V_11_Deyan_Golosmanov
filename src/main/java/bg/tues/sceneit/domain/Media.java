package bg.tues.sceneit.domain;

import java.util.Objects;

/**
 * A title that can be logged.
 */
public abstract class Media {

    protected static final String UNKNOWN_LENGTH = "Unknown length";

    private final Long id;
    private final MediaKey key;
    private final MediaInfo info;

    /**
     * @param id database id, or {@code null} for a title that has not been saved yet
     */
    protected Media(Long id, MediaKey key, MediaInfo info) {
        this.id = id;
        this.key = Objects.requireNonNull(key, "key");
        this.info = Objects.requireNonNull(info, "info");
    }

    /**
     * How long the title is, in the unit that makes sense for its kind.
     */
    public abstract String describeLength();

    public Long id() {
        return id;
    }

    public MediaKey key() {
        return key;
    }

    public MediaInfo info() {
        return info;
    }

    protected static Integer requirePositiveOrNull(Integer value, String name) {
        if (value != null && value <= 0) {
            throw new DomainRuleException(name + " must be positive");
        }
        return value;
    }
}
