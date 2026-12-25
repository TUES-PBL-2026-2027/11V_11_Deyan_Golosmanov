package bg.tues.sceneit.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Decides which endpoints are public and keeps logged-in users in a server-side session.
 */
@Configuration
public class SecurityConfig {

    static final String LOGIN_URL = "/api/auth/login";
    static final String LOGOUT_URL = "/api/auth/logout";
    private static final String REGISTER_URL = "/api/users";
    private static final String HEALTH_URL = "/api/health";
    private static final String ACTUATOR_HEALTH_URL = "/actuator/health";
    // Spring forwards unhandled errors here; it must stay open or every error would turn into a 401.
    private static final String ERROR_URL = "/error";

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain apiSecurity(HttpSecurity http,
                                           SecurityContextRepository securityContextRepository,
                                           AuthenticationEntryPoint authenticationEntryPoint) throws Exception {
        return http
                // CSRF tokens are not needed: the session cookie is SameSite=Strict, so the browser never sends it
                // with a request that starts on another site.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, REGISTER_URL, LOGIN_URL).permitAll()
                        .requestMatchers(HttpMethod.GET, HEALTH_URL, ACTUATOR_HEALTH_URL).permitAll()
                        .requestMatchers(ERROR_URL).permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(authenticationEntryPoint))
                .logout(logout -> logout
                        .logoutRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, LOGOUT_URL))
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .build();
    }
}
