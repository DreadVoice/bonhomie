package org.bonhomie.api;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The freshness dashboard: the moat made visible. A continuously re-verified
 * index is the defensible asset, so its state is public rather than hidden.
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
                        rs.getObject("oldest_verification", Instant.class),
                        rs.getObject("newest_verification", Instant.class)))
                .list();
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
