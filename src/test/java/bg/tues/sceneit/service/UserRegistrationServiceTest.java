package bg.tues.sceneit.service;

import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.support.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserRegistrationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");
    private static final String USERNAME = "deyan";
    private static final String EMAIL = "deyan@example.com";
    private static final String PASSWORD = "secret123";

    private InMemoryUserRepository userRepository;
    private UserRegistrationService service;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        service = new UserRegistrationService(
                userRepository,
                new FakePasswordHasher(),
                new RegistrationValidator(),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void registerSavesNewUser() {
        User user = service.register(USERNAME, EMAIL, PASSWORD);

        assertThat(user.id()).isNotNull();
        assertThat(user.username()).isEqualTo(USERNAME);
        assertThat(user.email()).isEqualTo(EMAIL);
        assertThat(user.createdAt()).isEqualTo(NOW);
        assertThat(userRepository.findByUsername(USERNAME)).contains(user);
    }

    @Test
    void registerRejectsTakenUsername() {
        service.register(USERNAME, EMAIL, PASSWORD);

        assertThatThrownBy(() -> service.register(USERNAME, "other@example.com", PASSWORD))
                .isInstanceOf(UsernameTakenException.class);
    }

    @Test
    void registerRejectsTakenEmail() {
        service.register(USERNAME, EMAIL, PASSWORD);

        assertThatThrownBy(() -> service.register("other", EMAIL, PASSWORD))
                .isInstanceOf(EmailTakenException.class);
    }

    @Test
    void registerRejectsTakenEmailWithDifferentCase() {
        service.register(USERNAME, EMAIL, PASSWORD);

        assertThatThrownBy(() -> service.register("other", "Deyan@Example.COM", PASSWORD))
                .isInstanceOf(EmailTakenException.class);
    }

    @Test
    void registerNormalizesEmailToTrimmedLowercase() {
        User user = service.register(USERNAME, "  Deyan@Example.COM ", PASSWORD);

        assertThat(user.email()).isEqualTo(EMAIL);
    }

    @Test
    void registerTrimsUsername() {
        User user = service.register("  " + USERNAME + " ", EMAIL, PASSWORD);

        assertThat(user.username()).isEqualTo(USERNAME);
    }

    @Test
    void registerRejectsTooShortUsername() {
        String tooShort = "a".repeat(RegistrationValidator.USERNAME_MIN_LENGTH - 1);

        assertThatThrownBy(() -> service.register(tooShort, EMAIL, PASSWORD))
                .isInstanceOf(InvalidRegistrationException.class)
                .hasMessageContaining("Username");
    }

    @Test
    void registerRejectsTooLongUsername() {
        String tooLong = "a".repeat(RegistrationValidator.USERNAME_MAX_LENGTH + 1);

        assertThatThrownBy(() -> service.register(tooLong, EMAIL, PASSWORD))
                .isInstanceOf(InvalidRegistrationException.class)
                .hasMessageContaining("Username");
    }

    @Test
    void registerRejectsUsernameWithInvalidCharacters() {
        assertThatThrownBy(() -> service.register("deyan!", EMAIL, PASSWORD))
                .isInstanceOf(InvalidRegistrationException.class)
                .hasMessageContaining("Username");
    }

    @Test
    void registerRejectsMissingUsername() {
        assertThatThrownBy(() -> service.register(null, EMAIL, PASSWORD))
                .isInstanceOf(InvalidRegistrationException.class);
    }

    @Test
    void registerRejectsInvalidEmail() {
        assertThatThrownBy(() -> service.register(USERNAME, "not-an-email", PASSWORD))
                .isInstanceOf(InvalidRegistrationException.class)
                .hasMessageContaining("Email");
    }

    @Test
    void registerRejectsShortPassword() {
        String tooShort = "a".repeat(RegistrationValidator.PASSWORD_MIN_LENGTH - 1);

        assertThatThrownBy(() -> service.register(USERNAME, EMAIL, tooShort))
                .isInstanceOf(InvalidRegistrationException.class)
                .hasMessageContaining("Password");
    }

    @Test
    void registerRejectsPasswordLongerThanBcryptLimit() {
        String tooLong = "a".repeat(RegistrationValidator.PASSWORD_MAX_BYTES + 1);

        assertThatThrownBy(() -> service.register(USERNAME, EMAIL, tooLong))
                .isInstanceOf(InvalidRegistrationException.class)
                .hasMessageContaining("Password");
    }

    @Test
    void registerStoresHashedPasswordNotPlainText() {
        service.register(USERNAME, EMAIL, PASSWORD);

        User stored = userRepository.findByUsername(USERNAME).orElseThrow();
        assertThat(stored.passwordHash())
                .isEqualTo(new FakePasswordHasher().hash(PASSWORD))
                .doesNotContain(PASSWORD);
    }

    @Test
    void registerDoesNotSaveUserWhenValidationFails() {
        assertThatThrownBy(() -> service.register(USERNAME, "not-an-email", PASSWORD))
                .isInstanceOf(InvalidRegistrationException.class);

        assertThat(userRepository.existsByUsername(USERNAME)).isFalse();
    }
}
