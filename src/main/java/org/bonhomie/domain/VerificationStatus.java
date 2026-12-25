package org.bonhomie.domain;

/**
 * How much a record is trusted. Rendered to the user on every result.
 *
 * <p>{@code VERIFIED} means a human confirmed it. {@code AI_INFERRED} was
 * extracted by the ingestion pipeline and is unconfirmed. {@code STALE} is past
 * its re-verification window. {@code REPORTED_CLOSED} means a user or partner
 * says it is gone, and is excluded from search entirely.
 */
public enum VerificationStatus {
    VERIFIED,
    AI_INFERRED,
    STALE,
    REPORTED_CLOSED
}
