package bg.tues.sceneit.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MediaTest {

    private static final MediaInfo INFO = new MediaInfo("Title", 2010, null, List.of(), null);

    @ParameterizedTest
    @CsvSource({"135,2h 15m", "120,2h 0m", "45,45m"})
    void movieDescribesLengthInHoursAndMinutes(int runtimeMinutes, String expected) {
        assertThat(new Movie(null, 1, INFO, runtimeMinutes).describeLength()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"1,1 season", "3,3 seasons"})
    void showDescribesLengthInSeasons(int seasonCount, String expected) {
        assertThat(new Show(null, 1, INFO, seasonCount).describeLength()).isEqualTo(expected);
    }

    @Test
    void lengthIsReportedAsUnknownWhenMissing() {
        assertThat(new Movie(null, 1, INFO, null).describeLength()).isEqualTo("Unknown length");
        assertThat(new Show(null, 1, INFO, null).describeLength()).isEqualTo("Unknown length");
    }

    @Test
    void movieAndShowWithSameTmdbIdHaveDifferentKeys() {
        assertThat(new Movie(null, 7, INFO, null).key()).isNotEqualTo(new Show(null, 7, INFO, null).key());
    }

    @Test
    void mediaRejectsNonPositiveTmdbId() {
        assertThatThrownBy(() -> new Movie(null, 0, INFO, null)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void mediaRejectsNonPositiveLength() {
        assertThatThrownBy(() -> new Movie(null, 1, INFO, 0)).isInstanceOf(DomainRuleException.class);
        assertThatThrownBy(() -> new Show(null, 1, INFO, 0)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void publicRatingRejectsValuesOutOfRange() {
        assertThatThrownBy(() -> new PublicRating(10.1, 5)).isInstanceOf(DomainRuleException.class);
        assertThatThrownBy(() -> new PublicRating(7, -1)).isInstanceOf(DomainRuleException.class);
    }
}
