-- HSDS core (Open Referral Human Services Data Specification, 3.x profile)
-- plus the provenance columns the product depends on. Provenance is NOT part of
-- HSDS: verification status, source excerpts and jurisdiction are what make the
-- index trustworthy, citable and safely filterable.

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- ---------------------------------------------------------------------------
-- Provenance vocabulary
-- ---------------------------------------------------------------------------
CREATE TYPE verification_status AS ENUM (
    'VERIFIED',          -- a human confirmed it
    'AI_INFERRED',       -- extracted by the ingestion pipeline, unconfirmed
    'STALE',             -- past its re-verification window
    'REPORTED_CLOSED'    -- a user or partner says it is gone
);

CREATE TYPE verified_by AS ENUM (
    'HUMAN_CALL',
    'HUMAN_EMAIL',
    'HUMAN_VISIT',
    'AI_RECHECK',
    'PARTNER_FEED'
);

-- Time horizon is the product's core triage axis. Someone with nowhere to sleep
-- tonight must never be shown a 90-day housing application in the same list.
CREATE TYPE time_horizon AS ENUM ('TONIGHT', 'THIS_WEEK', 'THIS_MONTH_PLUS');

-- ---------------------------------------------------------------------------
-- Reusable provenance block (applied per table below)
-- ---------------------------------------------------------------------------
-- verification_status, last_verified_at, verified_by, source_url,
-- source_excerpt, confidence, jurisdiction, created_at, updated_at

CREATE TABLE organization (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name                TEXT NOT NULL,
    alternate_name      TEXT,
    description         TEXT,
    email               TEXT,
    website             TEXT,
    legal_status        TEXT,
    tax_id              TEXT,
    year_incorporated   INTEGER,

    verification_status verification_status NOT NULL DEFAULT 'AI_INFERRED',
    last_verified_at    TIMESTAMPTZ,
    verified_by         verified_by,
    source_url          TEXT,
    source_excerpt      TEXT,
    confidence          NUMERIC(3,2) CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1)),
    jurisdiction        TEXT NOT NULL,   -- ISO 3166-1/3166-2, e.g. GB, GB-SHR, IN-MH, US-NY

    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE location (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    organization_id     UUID REFERENCES organization(id) ON DELETE CASCADE,
    name                TEXT,
    description         TEXT,
    transportation      TEXT,
    latitude            DOUBLE PRECISION,
    longitude           DOUBLE PRECISION,

    address_1           TEXT,
    address_2           TEXT,
    city                TEXT,
    region              TEXT,
    state_province      TEXT,
    postal_code         TEXT,
    country             TEXT,          -- ISO 3166-1 alpha-2

    verification_status verification_status NOT NULL DEFAULT 'AI_INFERRED',
    last_verified_at    TIMESTAMPTZ,
    verified_by         verified_by,
    source_url          TEXT,
    source_excerpt      TEXT,
    confidence          NUMERIC(3,2) CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1)),
    jurisdiction        TEXT NOT NULL,

    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE service (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    organization_id     UUID NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
    name                TEXT NOT NULL,
    alternate_name      TEXT,
    description         TEXT,
    url                 TEXT,
    email               TEXT,
    status              TEXT NOT NULL DEFAULT 'active',   -- HSDS: active|inactive|defunct|temporarily closed
    application_process TEXT,
    fees_description    TEXT,
    accreditations      TEXT,
    assured_date        DATE,
    wait_time           TEXT,
    alert               TEXT,

    -- Bonhomie additions
    horizon             time_horizon,
    languages           TEXT[] NOT NULL DEFAULT '{}',

    verification_status verification_status NOT NULL DEFAULT 'AI_INFERRED',
    last_verified_at    TIMESTAMPTZ,
    verified_by         verified_by,
    source_url          TEXT,
    source_excerpt      TEXT,     -- the exact sentence a citation points at
    confidence          NUMERIC(3,2) CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1)),
    jurisdiction        TEXT NOT NULL,

    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE service_at_location (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    service_id          UUID NOT NULL REFERENCES service(id)  ON DELETE CASCADE,
    location_id         UUID NOT NULL REFERENCES location(id) ON DELETE CASCADE,
    description         TEXT,
    UNIQUE (service_id, location_id)
);

CREATE TABLE schedule (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    service_id          UUID REFERENCES service(id) ON DELETE CASCADE,
    location_id         UUID REFERENCES location(id) ON DELETE CASCADE,
    service_at_location_id UUID REFERENCES service_at_location(id) ON DELETE CASCADE,
    valid_from          DATE,
    valid_to            DATE,
    opens_at            TIME,
    closes_at           TIME,
    byday               TEXT,          -- iCal RRULE BYDAY, e.g. MO,TU,WE
    description         TEXT,
    CHECK (service_id IS NOT NULL OR location_id IS NOT NULL OR service_at_location_id IS NOT NULL)
);

-- Eligibility as structured predicates, so retrieval can filter before the model
-- reasons, and so the reasoner can say "likely eligible, pending proof of income".
CREATE TABLE eligibility_rule (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    service_id          UUID NOT NULL REFERENCES service(id) ON DELETE CASCADE,
    attribute           TEXT NOT NULL,   -- age | income_monthly | household_size | residency | category | status
    operator            TEXT NOT NULL,   -- lt | lte | gt | gte | eq | in | exists
    value               TEXT,
    unit                TEXT,
    description         TEXT NOT NULL,   -- plain language, shown to the user
    source_excerpt      TEXT,            -- the clause this was derived from
    confidence          NUMERIC(3,2) CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1))
);

CREATE TABLE required_document (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    service_id          UUID NOT NULL REFERENCES service(id) ON DELETE CASCADE,
    document            TEXT NOT NULL,
    description         TEXT,
    mandatory           BOOLEAN NOT NULL DEFAULT TRUE,
    alternatives        TEXT,            -- what to do if the user does not have it
    source_excerpt      TEXT
);

CREATE TABLE phone (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    organization_id     UUID REFERENCES organization(id) ON DELETE CASCADE,
    service_id          UUID REFERENCES service(id) ON DELETE CASCADE,
    location_id         UUID REFERENCES location(id) ON DELETE CASCADE,
    number              TEXT NOT NULL,
    extension           TEXT,
    type                TEXT,            -- voice | sms | fax
    languages           TEXT[] NOT NULL DEFAULT '{}',
    description         TEXT
);

CREATE TABLE taxonomy_term (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code                TEXT NOT NULL UNIQUE,
    name                TEXT NOT NULL,
    description         TEXT,
    taxonomy            TEXT,            -- e.g. openeligibility, AIRS, ORUK
    parent_id           UUID REFERENCES taxonomy_term(id) ON DELETE SET NULL
);

CREATE TABLE service_taxonomy (
    service_id          UUID NOT NULL REFERENCES service(id) ON DELETE CASCADE,
    taxonomy_term_id    UUID NOT NULL REFERENCES taxonomy_term(id) ON DELETE CASCADE,
    PRIMARY KEY (service_id, taxonomy_term_id)
);

-- ---------------------------------------------------------------------------
-- Emergency escalation: checked BEFORE retrieval, never routed through the model.
-- A wrong answer here is the one genuinely catastrophic failure mode.
-- ---------------------------------------------------------------------------
CREATE TABLE emergency_contact (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    jurisdiction        TEXT NOT NULL,
    category            TEXT NOT NULL,   -- suicide | domestic_violence | child_safety | medical | general
    name                TEXT NOT NULL,
    number              TEXT,
    sms                 TEXT,
    url                 TEXT,
    languages           TEXT[] NOT NULL DEFAULT '{}',
    hours               TEXT,
    last_verified_at    TIMESTAMPTZ,
    UNIQUE (jurisdiction, category, name)
);

-- User reports of wrong or closed services. One tap downweights a listing
-- immediately rather than waiting for review.
CREATE TABLE service_report (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    service_id          UUID NOT NULL REFERENCES service(id) ON DELETE CASCADE,
    kind                TEXT NOT NULL,   -- closed | wrong_hours | wrong_address | not_eligible | other
    note                TEXT,
    reported_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved            BOOLEAN NOT NULL DEFAULT FALSE
);
