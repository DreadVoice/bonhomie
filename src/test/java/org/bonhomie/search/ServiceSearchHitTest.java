package org.bonhomie.search;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The citation rule is the product's central safety property, so it is tested
 * without Spring: these must hold even if everything else is broken.
 */
class ServiceSearchHitTest {

    private ServiceSearchHit hit(String sourceUrl, String sourceExcerpt) {
        return new ServiceSearchHit(
                UUID.randomUUID(), "Example Service", "description", "Example Org",
                "TONIGHT", "GB-SHR", "walk in", "Example Centre", "Shrewsbury",
                52.7, -2.75, 120.0, "VERIFIED", Instant.now(),
                sourceUrl, sourceExcerpt, new BigDecimal("0.90"), 3.2);
    }

    @Test
    @DisplayName("a hit with both a source URL and an excerpt is citable")
    void citableWhenFullyAttributed() {
        assertThat(hit("https://example.org/a", "The centre is open from 19:00.").isCitable()).isTrue();
    }

    @Test
    @DisplayName("a hit without an excerpt is never citable")
    void notCitableWithoutExcerpt() {
        assertThat(hit("https://example.org/a", null).isCitable()).isFalse();
        assertThat(hit("https://example.org/a", "   ").isCitable()).isFalse();
    }

    @Test
    @DisplayName("a hit without a source URL is never citable")
    void notCitableWithoutSourceUrl() {
        assertThat(hit(null, "The centre is open from 19:00.").isCitable()).isFalse();
        assertThat(hit("", "The centre is open from 19:00.").isCitable()).isFalse();
    }
}
