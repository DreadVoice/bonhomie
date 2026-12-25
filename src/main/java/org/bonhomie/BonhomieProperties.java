package org.bonhomie;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application configuration.
 *
 * <p>{@code models} holds two-tier routing: a cheap model triages an incoming
 * situation, a strong model reasons about eligibility. Most requests never
 * reach the strong model, which keeps cost and latency sane.
 *
 * <p>{@code requireCitations} enforces the central safety property: a result
 * lacking a source excerpt is withheld rather than rendered.
 */
@ConfigurationProperties(prefix = "bonhomie")
public record BonhomieProperties(Models models, Search search, boolean requireCitations) {

    public record Models(String triage, String reasoner) {}

    public record Search(int defaultRadiusMetres, int maxResults) {}
}
