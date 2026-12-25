package org.bonhomie.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credentials for the administrative endpoints.
 *
 * <p>The key is supplied by the environment and has no default. An absent key
 * does not open the endpoints: {@link AdminApiKeyFilter} refuses every
 * administrative request when none is configured, so a misconfigured deployment
 * fails closed rather than silently exposing ingestion to the internet.
 *
 * <p>{@code header} is configurable only so a deployment can sit behind a proxy
 * that reserves the default name. It is not a security measure.
 */
@ConfigurationProperties(prefix = "bonhomie.security.admin")
public record AdminSecurityProperties(String apiKey, String header) {

    private static final String DEFAULT_HEADER = "X-API-Key";

    public AdminSecurityProperties {
        header = header == null || header.isBlank() ? DEFAULT_HEADER : header;
    }

    public boolean configured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
