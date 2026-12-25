package org.bonhomie.api;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The freshness dashboard: the moat made visible.
 *
 * <p>Features are copyable; a continuously re-verified index is not. Its state
 * is published rather than hidden, so anyone can see how much of the index is
 * human-verified, how much was never checked, and how much is overdue.
 *
 * <p>Timestamps are read with {@code getTimestamp} rather than
 * {@code getObject(String, Instant.class)}, which the PostgreSQL driver does
 * not support for {@code timestamptz}.
 */
@RestController
@RequestMapping("/api/v1/freshness")
public class FreshnessController {

    private final JdbcClient jdbc;

    public FreshnessController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<FreshnessRow> freshness() {
        return jdbc.sql("""
                SELECT jurisdiction,
                       verification_status::text AS verification_status,
                       service_count,
                       never_verified,
                       overdue,
                       oldest_verification,
                       newest_verification
                FROM service_freshness
                ORDER BY jurisdiction, verification_status
                """)
                .query((rs, rowNum) -> new FreshnessRow(
                        rs.getString("jurisdiction"),
                        rs.getString("verification_status"),
                        rs.getLong("service_count"),
                        rs.getLong("never_verified"),
                        rs.getLong("overdue"),
                        toInstant(rs.getTimestamp("oldest_verification")),
                        toInstant(rs.getTimestamp("newest_verification"))))
                .list();
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    public record FreshnessRow(
            String jurisdiction,
            String verificationStatus,
            long serviceCount,
            long neverVerified,
            long overdue,
            Instant oldestVerification,
            Instant newestVerification
    ) {}
}
