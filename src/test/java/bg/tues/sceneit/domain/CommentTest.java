package bg.tues.sceneit.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommentTest {

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");
    private static final UserProfile IVAN = new UserProfile(2, "ivan");

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void commentRejectsMissingText(String text) {
        assertThatThrownBy(() -> Comment.unsaved(1, IVAN, text, NOW)).isInstanceOf(DomainRuleException.class);
    }

    @Test
    void commentAcceptsLongestTextAndRejectsLonger() {
        String longest = "a".repeat(Comment.TEXT_MAX_LENGTH);

        assertThat(Comment.unsaved(1, IVAN, longest, NOW).text()).isEqualTo(longest);
        assertThatThrownBy(() -> Comment.unsaved(1, IVAN, longest + "a", NOW))
                .isInstanceOf(DomainRuleException.class);
    }

    @Test
    void commentTrimsText() {
        assertThat(Comment.unsaved(1, IVAN, "  Same!  ", NOW).text()).isEqualTo("Same!");
    }
}
