package org.bonhomie.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates administrative requests against a single shared API key.
 *
 * <p>A shared key, not a user system. The only administrative action today is
 * triggering ingestion from public open-data feeds, and inventing accounts and
 * passwords for that would add a credential store to protect without protecting
 * anything more.
 *
 * <p>Fails closed. When no key is configured the filter authenticates nobody, so
 * a deployment that forgets to set one serves 401 on every administrative route
 * rather than leaving ingestion open. This is logged once at startup, not per
 * request, so the warning is visible without flooding the log.
 *
 * <p>Comparison is constant time via {@link MessageDigest#isEqual}. A plain
 * {@code equals} leaks the length of the matching prefix through timing, which
 * is enough to recover a key one character at a time.
 *
 * <p>The key is never logged, echoed in a response, or placed in a URL, and the
 * filter rejects a key supplied as a query parameter, since those are recorded
 * by proxies, browser history and server access logs.
 *
 * <p>Not a {@code @Component}. Spring Boot auto-registers any filter bean with
 * the servlet container, which would run this on every request in addition to
 * its place in the security chain. {@code SecurityConfig} constructs it instead,
 * so it runs exactly once and only where it is wired.
 *
 * <p>The rejection writes its status directly rather than calling
 * {@code sendError}, which dispatches to {@code /error} and re-enters the
 * security chain, replacing the real status with an authorization failure.
 */
public class AdminApiKeyFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AdminApiKeyFilter.class);

    private static final String ADMIN_PATH_PREFIX = "/api/v1/admin/";
    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";
    private static final String ADMIN_PRINCIPAL = "admin-api-key";

    private final AdminSecurityProperties properties;

    public AdminApiKeyFilter(AdminSecurityProperties properties) {
        this.properties = properties;
        if (!properties.configured()) {
            log.warn("No bonhomie.security.admin.api-key configured: administrative endpoints are disabled");
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(ADMIN_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        if (request.getParameter("apiKey") != null || request.getParameter("api_key") != null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\":\"Supply the API key in the %s header, not a query parameter.\"}"
                            .formatted(properties.header()));
            return;
        }

        String presented = request.getHeader(properties.header());

        if (properties.configured() && presented != null && matches(presented)) {
            SecurityContextHolder.getContext().setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(
                            ADMIN_PRINCIPAL, null,
                            List.of(new SimpleGrantedAuthority(ADMIN_AUTHORITY))));
        }

        chain.doFilter(request, response);
    }

    private boolean matches(String presented) {
        return MessageDigest.isEqual(
                presented.getBytes(StandardCharsets.UTF_8),
                properties.apiKey().getBytes(StandardCharsets.UTF_8));
    }
}
