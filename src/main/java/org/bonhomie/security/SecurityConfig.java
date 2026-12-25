package org.bonhomie.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpStatus;

/**
 * Access rules.
 *
 * <p>Only {@code /api/v1/admin/**} is protected. Search, emergency lookup and
 * the freshness dashboard are deliberately open, because the product exists to
 * be a front door: someone with nowhere to sleep tonight cannot be asked to
 * hold an account, and an index that demands a credential to read is not a
 * public good. The freshness dashboard is public for the same reason it exists,
 * which is to let anyone audit how much of the index is actually verified.
 *
 * <p>Service reports are open too. A wrong or closed listing costs someone a
 * wasted journey, so reporting one must never be gated. The route accepts only
 * a report kind and a note, writes to a separate table, and the one
 * automatic consequence, marking a service closed, is reversible.
 *
 * <p>Stateless, with no session, no form login and no HTTP Basic. CSRF
 * protection is disabled because there is no cookie or session for an attacker
 * to ride; the only authenticated route is driven by a header that a browser
 * will not attach on a cross-site request.
 *
 * <p>{@code /error} is permitted. The container dispatches there to render any
 * 4xx or 5xx body, and that dispatch re-enters this chain; denying it replaces
 * every real error status with an authorization failure, which is how a
 * deliberate 400 ends up reported as a 401.
 *
 * <p>Missing or invalid credentials return 401 rather than Spring's default
 * 403. With no authentication scheme registered the default entry point reports
 * the request as forbidden, which tells a caller their key was rejected when in
 * fact none was recognised. The distinction matters to anyone integrating
 * against the API.
 */
@Configuration
public class SecurityConfig {

    private final AdminApiKeyFilter adminApiKeyFilter;

    public SecurityConfig(AdminSecurityProperties adminSecurityProperties) {
        this.adminApiKeyFilter = new AdminApiKeyFilter(adminSecurityProperties);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(adminApiKeyFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/search").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/services/*/reports").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/emergency").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/freshness").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().denyAll())
                .build();
    }
}
