package org.bonhomie.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Covers the properties that make the administrative gate trustworthy rather
 * than decorative: that it fails closed with no key configured, that a wrong
 * key authenticates nobody, and that a key offered in the URL is refused
 * outright instead of being accepted from a place that proxies and access logs
 * record in plain text.
 */
class AdminApiKeyFilterTest {

    private static final String KEY = "bbaa4f1c9d5e4a0f8c3b7e2d1a6f9c04";
    private static final String ADMIN_PATH = "/api/v1/admin/ingest/oruk";

    private final MockFilterChain chain = new MockFilterChain();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private AdminApiKeyFilter filterWithKey(String key) {
        return new AdminApiKeyFilter(new AdminSecurityProperties(key, null));
    }

    private MockHttpServletRequest adminRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", ADMIN_PATH);
        request.setRequestURI(ADMIN_PATH);
        return request;
    }

    private Authentication currentAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    @DisplayName("a correct key authenticates as ROLE_ADMIN")
    void correctKeyAuthenticates() throws ServletException, IOException {
        MockHttpServletRequest request = adminRequest();
        request.addHeader("X-API-Key", KEY);

        filterWithKey(KEY).doFilter(request, response, chain);

        assertThat(currentAuthentication()).isNotNull();
        assertThat(currentAuthentication().getAuthorities())
                .extracting(Object::toString)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("a wrong key authenticates nobody")
    void wrongKeyAuthenticatesNobody() throws ServletException, IOException {
        MockHttpServletRequest request = adminRequest();
        request.addHeader("X-API-Key", "not-the-key");

        filterWithKey(KEY).doFilter(request, response, chain);

        assertThat(currentAuthentication()).isNull();
    }

    @Test
    @DisplayName("a correct prefix is not enough")
    void prefixOfKeyIsRejected() throws ServletException, IOException {
        MockHttpServletRequest request = adminRequest();
        request.addHeader("X-API-Key", KEY.substring(0, KEY.length() - 1));

        filterWithKey(KEY).doFilter(request, response, chain);

        assertThat(currentAuthentication()).isNull();
    }

    @Test
    @DisplayName("with no key configured, even a blank presented key authenticates nobody")
    void failsClosedWhenUnconfigured() throws ServletException, IOException {
        MockHttpServletRequest request = adminRequest();
        request.addHeader("X-API-Key", "");

        filterWithKey(null).doFilter(request, response, chain);

        assertThat(currentAuthentication()).isNull();
    }

    @Test
    @DisplayName("a key offered as a query parameter is refused with 400")
    void refusesKeyInQueryString() throws ServletException, IOException {
        MockHttpServletRequest request = adminRequest();
        request.addParameter("apiKey", KEY);

        filterWithKey(KEY).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(currentAuthentication()).isNull();
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    @DisplayName("public routes bypass the filter entirely")
    void doesNotFilterPublicRoutes() {
        MockHttpServletRequest search = new MockHttpServletRequest("POST", "/api/v1/search");
        search.setRequestURI("/api/v1/search");

        assertThat(filterWithKey(KEY).shouldNotFilter(search)).isTrue();
        assertThat(filterWithKey(KEY).shouldNotFilter(adminRequest())).isFalse();
    }

    @Test
    @DisplayName("the header name defaults when unset and is reported as unconfigured without a key")
    void propertyDefaults() {
        assertThat(new AdminSecurityProperties(KEY, null).header()).isEqualTo("X-API-Key");
        assertThat(new AdminSecurityProperties(KEY, "  ").header()).isEqualTo("X-API-Key");
        assertThat(new AdminSecurityProperties(KEY, null).configured()).isTrue();
        assertThat(new AdminSecurityProperties(null, null).configured()).isFalse();
        assertThat(new AdminSecurityProperties("   ", null).configured()).isFalse();
    }
}
