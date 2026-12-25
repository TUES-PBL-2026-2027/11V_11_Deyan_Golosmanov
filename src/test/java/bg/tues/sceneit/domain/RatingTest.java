package bg.tues.sceneit.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RatingTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 10})
    void ratingAcceptsValuesFromOneToTen(int value) {
        assertThat(new Rating(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 11})
    void ratingRejectsValuesOutsideOneToTen(int value) {
        assertThatThrownBy(() -> new Rating(value)).isInstanceOf(DomainRuleException.class);
    }
}
