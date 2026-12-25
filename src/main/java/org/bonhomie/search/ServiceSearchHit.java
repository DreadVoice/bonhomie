package org.bonhomie.search;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One retrieval result.
 *
 * <p>Provenance travels with the row, so the layer that renders it can drop
 * anything uncitable without a second query. {@link #isCitable()} is the
 * enforcement point for the product's central rule: no source excerpt and no
 * source URL means no rendered claim. It is checked in code rather than asked
 * for in a prompt.
 */
public record ServiceSearchHit(
        UUID serviceId,
        String serviceName,
        String description,
        String organizationName,
        String horizon,
        String jurisdiction,
        String applicationProcess,
        String locationName,
        String city,
        Double latitude,
        Double longitude,
        Double distanceMetres,
        String verificationStatus,
        Instant lastVerifiedAt,
        String sourceUrl,
        String sourceExcerpt,
        BigDecimal confidence,
        double score
) {
    public boolean isCitable() {
        return sourceExcerpt != null && !sourceExcerpt.isBlank() && sourceUrl != null && !sourceUrl.isBlank();
    }
}
