package org.bonhomie.ingest.oruk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Guards the GeoJSON coordinate order.
 *
 * <p>GeoJSON is longitude first, which is the reverse of how latitude and
 * longitude are usually spoken and written. Reading the pair the wrong way
 * round does not throw: it silently relocates every ingested service, and
 * Buckinghamshire's records would land off the coast of Somalia while still
 * looking like valid data. A proximity search would then quietly return
 * nothing useful, with no error anywhere to explain why.
 */
class OrukGeometryTest {

    @Test
    @DisplayName("GeoJSON coordinates are read longitude first")
    void readsCoordinatesInGeoJsonOrder() {
        Oruk.Geometry burnhamFamilyHub = new Oruk.Geometry("Point", List.of(-0.6622, 51.5349));

        assertThat(burnhamFamilyHub.longitude()).isCloseTo(-0.6622, within(0.0001));
        assertThat(burnhamFamilyHub.latitude()).isCloseTo(51.5349, within(0.0001));
    }

    @Test
    @DisplayName("missing or malformed coordinates yield null rather than an exception")
    void toleratesMissingCoordinates() {
        assertThat(new Oruk.Geometry("Point", null).latitude()).isNull();
        assertThat(new Oruk.Geometry("Point", List.of()).longitude()).isNull();
        assertThat(new Oruk.Geometry("Point", List.of(1.0)).latitude()).isNull();
    }

    @Test
    @DisplayName("a page reports zero elements and a non-final page when the feed omits them")
    void toleratesMissingEnvelopeFields() {
        Oruk.Page page = new Oruk.Page(null, null, null, null, List.of());

        assertThat(page.totalElementsOrZero()).isZero();
        assertThat(page.isLastPage()).isFalse();
    }
}
