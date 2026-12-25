-- Retrieval support: geo, full-text, vectors, freshness.
-- All three retrieval modes live in one database, ranked together in SQL.

-- ---------------------------------------------------------------------------
-- Geo: a generated geography column keeps PostGIS radius queries fast without
-- forcing hibernate-spatial into the JPA layer. Entities keep plain lat/lon.
-- ---------------------------------------------------------------------------
ALTER TABLE location
    ADD COLUMN geo geography(Point, 4326)
    GENERATED ALWAYS AS (
        ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)::geography
    ) STORED;

CREATE INDEX idx_location_geo         ON location USING GIST (geo);
CREATE INDEX idx_location_jurisdiction ON location (jurisdiction);
CREATE INDEX idx_location_org          ON location (organization_id);

-- ---------------------------------------------------------------------------
-- Full-text: 'simple' rather than 'english' on purpose. The index is
-- multilingual, and language-specific stemming would silently degrade
-- non-English content.
-- ---------------------------------------------------------------------------
ALTER TABLE service
    ADD COLUMN search_tsv tsvector
    GENERATED ALWAYS AS (
        to_tsvector('simple',
            coalesce(name, '') || ' ' ||
            coalesce(alternate_name, '') || ' ' ||
            coalesce(description, '') || ' ' ||
            coalesce(application_process, ''))
    ) STORED;

CREATE INDEX idx_service_tsv          ON service USING GIN (search_tsv);
CREATE INDEX idx_service_name_trgm    ON service USING GIN (name gin_trgm_ops);
CREATE INDEX idx_service_jurisdiction ON service (jurisdiction);
CREATE INDEX idx_service_horizon      ON service (horizon);
CREATE INDEX idx_service_status       ON service (status);
CREATE INDEX idx_service_verification ON service (verification_status, last_verified_at);
CREATE INDEX idx_service_org          ON service (organization_id);

CREATE INDEX idx_sal_service  ON service_at_location (service_id);
CREATE INDEX idx_sal_location ON service_at_location (location_id);
CREATE INDEX idx_elig_service ON eligibility_rule (service_id);
CREATE INDEX idx_doc_service  ON required_document (service_id);
CREATE INDEX idx_emergency_jurisdiction ON emergency_contact (jurisdiction, category);

-- ---------------------------------------------------------------------------
-- Vectors: table owned by Flyway, not by Spring AI (initialize-schema: false),
-- so the schema stays versioned. Dimensions come from the Flyway placeholder so
-- they always match the configured embedding provider.
-- ---------------------------------------------------------------------------
CREATE TABLE vector_store (
    id        UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    content   TEXT,
    metadata  JSONB,
    embedding vector(${embeddingDimensions})
);

CREATE INDEX idx_vector_store_embedding
    ON vector_store USING HNSW (embedding vector_cosine_ops);

CREATE INDEX idx_vector_store_metadata ON vector_store USING GIN (metadata);

-- ---------------------------------------------------------------------------
-- updated_at maintenance
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION touch_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_touch_organization BEFORE UPDATE ON organization
    FOR EACH ROW EXECUTE FUNCTION touch_updated_at();
CREATE TRIGGER trg_touch_service BEFORE UPDATE ON service
    FOR EACH ROW EXECUTE FUNCTION touch_updated_at();
CREATE TRIGGER trg_touch_location BEFORE UPDATE ON location
    FOR EACH ROW EXECUTE FUNCTION touch_updated_at();

-- ---------------------------------------------------------------------------
-- Freshness: this view backs the dashboard, and the dashboard is the moat made
-- visible. A service unverified for 90 days is treated as stale.
-- ---------------------------------------------------------------------------
CREATE VIEW service_freshness AS
SELECT
    s.jurisdiction,
    s.verification_status,
    count(*)                                                      AS service_count,
    count(*) FILTER (WHERE s.last_verified_at IS NULL)             AS never_verified,
    count(*) FILTER (WHERE s.last_verified_at < now() - INTERVAL '90 days') AS overdue,
    min(s.last_verified_at)                                        AS oldest_verification,
    max(s.last_verified_at)                                        AS newest_verification
FROM service s
GROUP BY s.jurisdiction, s.verification_status;
