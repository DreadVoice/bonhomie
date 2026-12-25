package org.bonhomie.ingest.oruk;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

/**
 * Wire model for an Open Referral UK v1 service directory feed.
 *
 * <p>This is ORUK v1 as councils actually publish it, which is a profile of
 * HSDS carrying local extensions (age bands, SEND needs, local offer) rather
 * than strict HSDS 3.x. Unknown properties are ignored so a council adding a
 * field never breaks ingestion, and every field is nullable because real feeds
 * leave most of them empty.
 *
 * <p>The pagination envelope is camelCase while the records inside it are
 * snake_case, so {@link Page} pins its property names explicitly. Left to the
 * mapper's snake_case strategy, {@code totalPages} resolves to null and
 * deserialisation fails on a primitive. Its fields are boxed for the same
 * reason: a feed is free to omit any of them.
 *
 * <p>Coordinates are GeoJSON order, longitude first. Reading them as
 * latitude-first silently places every service in the wrong hemisphere, so
 * {@link Geometry#latitude()} and {@link Geometry#longitude()} exist to make
 * the order explicit at the call site.
 */
public final class Oruk {

    private Oruk() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Page(
            @JsonProperty("number") Integer number,
            @JsonProperty("totalPages") Integer totalPages,
            @JsonProperty("totalElements") Integer totalElements,
            @JsonProperty("last") Boolean last,
            @JsonProperty("content") List<Service> content
    ) {
        public int totalElementsOrZero() {
            return totalElements != null ? totalElements : 0;
        }

        public boolean isLastPage() {
            return Boolean.TRUE.equals(last);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Service(
            Long id,
            String name,
            String description,
            String url,
            String status,
            Instant updatedAt,
            Integer minAge,
            Integer maxAge,
            Boolean free,
            Boolean needsReferral,
            Organisation organisation,
            List<Location> locations,
            List<Schedule> regularSchedules,
            List<Contact> contacts,
            List<Taxonomy> taxonomies
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Organisation(
            Long id,
            String name,
            String description,
            String email,
            String url
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Location(
            Long id,
            String name,
            String address1,
            String city,
            String stateProvince,
            String postalCode,
            String country,
            Geometry geometry
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Geometry(String type, List<Double> coordinates) {

        public Double longitude() {
            return coordinates != null && coordinates.size() >= 2 ? coordinates.get(0) : null;
        }

        public Double latitude() {
            return coordinates != null && coordinates.size() >= 2 ? coordinates.get(1) : null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Schedule(
            Long id,
            String weekday,
            String opensAt,
            String closesAt,
            String byday,
            String description
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Contact(Long id, String name, String title, String email, String phone) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Taxonomy(Long id, String name, String slug, Long parentId) {}
}
