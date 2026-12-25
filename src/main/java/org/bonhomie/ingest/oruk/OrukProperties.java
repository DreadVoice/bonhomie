package org.bonhomie.ingest.oruk;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for one Open Referral UK feed.
 *
 * <p>One council is one configured feed. {@code sourceSystem} namespaces that
 * council's own record ids, since a feed id is only unique within its feed, and
 * {@code jurisdiction} is the ISO 3166-2 code every ingested record is stamped
 * with so retrieval can filter on it.
 *
 * <p>{@code maxPages} exists to be polite to a public council API and to keep a
 * demo ingest bounded. Buckinghamshire alone publishes several thousand
 * services, which is far more than a hackathon needs to prove the pipeline.
 */
@ConfigurationProperties(prefix = "bonhomie.ingest.oruk")
public record OrukProperties(
        String baseUrl,
        String sourceSystem,
        String jurisdiction,
        int perPage,
        int maxPages,
        long pauseMillis
) {}
