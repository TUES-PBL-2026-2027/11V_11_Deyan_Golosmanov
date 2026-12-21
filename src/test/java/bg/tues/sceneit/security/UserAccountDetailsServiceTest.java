package bg.tues.sceneit.security;

import bg.tues.sceneit.domain.User;
import bg.tues.sceneit.support.InMemoryUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserAccountDetailsServiceTest {

    private static final String USERNAME = "deyan";
    private static final String PASSWORD_HASH = "stored-hash";

    private UserAccountDetailsService service;

    @BeforeEach
    void setUp() {
        InMemoryUserRepository userRepository = new InMemoryUserRepository();
        userRepository.save(User.unsaved(USERNAME, "deyan@example.com", PASSWORD_HASH, Instant.EPOCH));
        service = new UserAccountDetailsService(userRepository);
    }

    @Test
    void loadUserByUsernameReturnsStoredHash() {
        UserDetails details = service.loadUserByUsername(USERNAME);

        assertThat(details.getUsername()).isEqualTo(USERNAME);
        assertThat(details.getPassword()).isEqualTo(PASSWORD_HASH);
    }

    @Test
    void loadUserByUsernameIgnoresSurroundingSpaces() {
        assertThat(service.loadUserByUsername("  " + USERNAME + " ").getUsername()).isEqualTo(USERNAME);
    }

    @Test
    void loadUserByUsernameRejectsUnknownUser() {
        assertThatThrownBy(() -> service.loadUserByUsername("nobody"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
