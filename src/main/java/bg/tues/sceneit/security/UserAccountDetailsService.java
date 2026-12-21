package bg.tues.sceneit.security;

import bg.tues.sceneit.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Lets Spring Security find SceneIt accounts by username when someone logs in.
 */
@Service
public class UserAccountDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public UserAccountDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Registration trims usernames, so login trims too; otherwise " deyan" could never log in.
    @Override
    public UserDetails loadUserByUsername(String username) {
        return userRepository.findByUsername(username.strip())
                .map(AuthenticatedUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("No account with this username"));
    }
}
