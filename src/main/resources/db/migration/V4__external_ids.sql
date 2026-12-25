-- External identifiers, so ingestion from a partner feed is idempotent.
--
-- Without these, re-running an adapter duplicates every record. A feed's own id
-- is only unique within that feed, so the key is (source_system, external_id).
-- Hand-entered rows keep NULLs and are excluded from the unique indexes.

ALTER TABLE organization
    ADD COLUMN source_system TEXT,
    ADD COLUMN external_id   TEXT;

ALTER TABLE service
    ADD COLUMN source_system TEXT,
    ADD COLUMN external_id   TEXT;

ALTER TABLE location
    ADD COLUMN source_system TEXT,
    ADD COLUMN external_id   TEXT;

CREATE UNIQUE INDEX idx_organization_external
    ON organization (source_system, external_id)
    WHERE source_system IS NOT NULL AND external_id IS NOT NULL;

CREATE UNIQUE INDEX idx_service_external
    ON service (source_system, external_id)
    WHERE source_system IS NOT NULL AND external_id IS NOT NULL;

CREATE UNIQUE INDEX idx_location_external
    ON location (source_system, external_id)
    WHERE source_system IS NOT NULL AND external_id IS NOT NULL;
