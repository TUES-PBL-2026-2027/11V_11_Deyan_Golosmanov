package bg.tues.sceneit.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class BCryptPasswordHasherTest {

    // The lowest strength BCrypt allows, so the tests stay fast.
    private static final int TEST_STRENGTH = 4;
    private static final String RAW_PASSWORD = "secret123";

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(TEST_STRENGTH);
    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher(encoder);

    @Test
    void hashDoesNotContainRawPassword() {
        assertThat(hasher.hash(RAW_PASSWORD)).doesNotContain(RAW_PASSWORD);
    }

    @Test
    void hashMatchesOriginalPassword() {
        assertThat(encoder.matches(RAW_PASSWORD, hasher.hash(RAW_PASSWORD))).isTrue();
    }

    @Test
    void hashingSamePasswordTwiceGivesDifferentHashes() {
        assertThat(hasher.hash(RAW_PASSWORD)).isNotEqualTo(hasher.hash(RAW_PASSWORD));
    }
}
