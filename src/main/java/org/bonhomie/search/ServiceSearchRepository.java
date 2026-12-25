package org.bonhomie.search;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Hybrid retrieval in one SQL statement: Postgres full-text, PostGIS distance
 * and a hard jurisdiction filter, ranked together.
 *
 * <p>The vector term is deliberately absent until an embedding provider is
 * configured. Anthropic has no embeddings API, so {@code vector_store} stays
 * empty until a second provider is wired in; adding the term then is a join on
 * {@code vector_store} plus a {@code 1 - (embedding <=> :queryEmbedding)}
 * contribution to the score.
 */
@Repository
public class ServiceSearchRepository {

    private static final String SQL = """
            SELECT s.id              AS service_id,
                   s.name            AS service_name,
                   s.description     AS description,
                   o.name            AS organization_name,
                   s.horizon::text   AS horizon,
                   s.jurisdiction    AS jurisdiction,
                   s.application_process AS application_process,
                   l.name            AS location_name,
                   l.city            AS city,
                   l.latitude        AS latitude,
                   l.longitude       AS longitude,
                   CASE WHEN :hasGeo AND l.geo IS NOT NULL
                        THEN ST_Distance(l.geo, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography)
                   END               AS distance_metres,
                   s.verification_status::text AS verification_status,
                   s.last_verified_at AS last_verified_at,
                   s.source_url       AS source_url,
                   s.source_excerpt   AS source_excerpt,
                   s.confidence       AS confidence,
                   (
                     -- lexical relevance
                     CASE WHEN :hasText
                          THEN ts_rank(s.search_tsv, plainto_tsquery('simple', :text)) * 4.0
                          ELSE 0.0 END
                     -- proximity, decaying over the search radius
                   + CASE WHEN :hasGeo AND l.geo IS NOT NULL
                          THEN greatest(0.0,
                                 1.0 - (ST_Distance(l.geo, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography)
                                        / NULLIF(:radius, 0))) * 2.0
                          ELSE 0.0 END
                     -- trust: verified records outrank unconfirmed ones
                   + CASE s.verification_status
                          WHEN 'VERIFIED'        THEN 1.5
                          WHEN 'AI_INFERRED'     THEN 0.0
                          WHEN 'STALE'           THEN -1.0
                          WHEN 'REPORTED_CLOSED' THEN -5.0
                     END
                     -- freshness
                   + CASE WHEN s.last_verified_at > now() - INTERVAL '90 days' THEN 0.5 ELSE 0.0 END
                     -- language match
                   + CASE WHEN :language IS NOT NULL AND :language = ANY (s.languages) THEN 0.5 ELSE 0.0 END
                   )                 AS score
            FROM service s
            JOIN organization o ON o.id = s.organization_id
            LEFT JOIN service_at_location sal ON sal.service_id = s.id
            LEFT JOIN location l ON l.id = sal.location_id
            WHERE s.jurisdiction LIKE :jurisdictionPrefix
              AND s.status = 'active'
              AND s.verification_status <> 'REPORTED_CLOSED'
              AND (NOT :hasText OR s.search_tsv @@ plainto_tsquery('simple', :text))
              AND (:horizon IS NULL OR s.horizon::text = :horizon)
              AND (NOT :hasGeo OR l.geo IS NULL
                   OR ST_DWithin(l.geo, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography, :radius))
            ORDER BY score DESC, distance_metres ASC NULLS LAST
            LIMIT :limit
            """;

    private final JdbcClient jdbc;

    public ServiceSearchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ServiceSearchHit> search(ServiceSearchQuery q, int defaultRadiusMetres) {
        int radius = q.radiusMetres() != null ? q.radiusMetres() : defaultRadiusMetres;

        return jdbc.sql(SQL)
                .param("text", q.hasText() ? q.text() : "")
                .param("hasText", q.hasText())
                .param("hasGeo", q.hasGeo())
                .param("lat", q.hasGeo() ? q.latitude() : 0.0)
                .param("lon", q.hasGeo() ? q.longitude() : 0.0)
                .param("radius", (double) radius)
                // Prefix match so GB matches GB-SHR, but never GB-SHR matching IN-MH.
                .param("jurisdictionPrefix", q.jurisdiction() + "%")
                .param("horizon", q.horizon() != null ? q.horizon().name() : null)
                .param("language", q.language())
                .param("limit", q.limit())
                .query((rs, rowNum) -> new ServiceSearchHit(
                        rs.getObject("service_id", java.util.UUID.class),
                        rs.getString("service_name"),
                        rs.getString("description"),
                        rs.getString("organization_name"),
                        rs.getString("horizon"),
                        rs.getString("jurisdiction"),
                        rs.getString("application_process"),
                        rs.getString("location_name"),
                        rs.getString("city"),
                        (Double) rs.getObject("latitude"),
                        (Double) rs.getObject("longitude"),
                        (Double) rs.getObject("distance_metres"),
                        rs.getString("verification_status"),
                        rs.getObject("last_verified_at", java.time.Instant.class),
                        rs.getString("source_url"),
                        rs.getString("source_excerpt"),
                        rs.getBigDecimal("confidence"),
                        rs.getDouble("score")))
                .list();
    }
}
