# Bonhomie

A universal front door to public and NGO services.

Every country funds help. Almost none has a usable front door. Describe a
situation in your own words, in your own language, and get a ranked, cited,
time-sorted list of what you are entitled to.

**Architecture:** one universal intake and reasoning layer over pluggable,
jurisdiction-specific service indexes, all stored in
[HSDS](https://openreferral.readthedocs.io/en/latest/) (Open Referral) form.
Adding a country is an integration, not a rewrite.

---

## Stack

| Layer | Choice |
| --- | --- |
| Runtime | Java 21, Spring Boot 4.2.1 |
| AI | Spring AI 2.1.1, Anthropic Claude |
| Data | PostgreSQL 17 + PostGIS + pgvector (one database, three retrieval modes) |
| Schema | Flyway (Flyway owns the schema; Hibernate is `validate` only) |
| Ingestion | Apache Tika, jsoup, networknt json-schema-validator |

Two-tier model routing: `claude-haiku-5-5` triages, `claude-opus-5` reasons
about eligibility. Most requests never reach the strong model.

**Embeddings need a second provider.** Anthropic has no embeddings API, so
Claude handles reasoning while embeddings come from elsewhere. Set
`EMBEDDING_DIMENSIONS` to match whatever you pick (OpenAI `text-embedding-3-small`
= 1536, Voyage `voyage-3` = 1024); it feeds both the Flyway placeholder that
sizes the `vector_store` column and the pgvector store config.

## Running it

```bash
cp .env.example .env     # then fill in ANTHROPIC_API_KEY
docker compose up -d     # Postgres + PostGIS + pgvector
mvn spring-boot:run
```

Flyway applies the schema and the demo seed on first boot.

```bash
curl -s localhost:8080/actuator/health

curl -s -X POST localhost:8080/api/v1/search \
  -H 'content-type: application/json' \
  -d '{"text":"nowhere to sleep","jurisdiction":"GB","latitude":52.7069,"longitude":-2.7527}'

curl -s 'localhost:8080/api/v1/emergency?jurisdiction=GB'
curl -s localhost:8080/api/v1/freshness
```

## Layout

```
src/main/java/org/bonhomie/
  domain/    HSDS entities + provenance (Organization, ServiceRecord, Location, ...)
  repo/      Spring Data repositories
  search/    hybrid retrieval (full-text + PostGIS + vectors) and time-horizon triage
  api/       search, emergency escalation, freshness dashboard, user reports
  ingest/    anything -> HSDS pipeline (see ingest/README.md)
src/main/resources/db/migration/
  V1__hsds_core.sql                 HSDS core + provenance columns
  V2__indexes_geo_fts_vectors.sql   geo, full-text, vector indexes, freshness view
  V3__demo_seed.sql                 PLACEHOLDER data - replace before any demo
```

## The four invariants

These are enforced in code, not in prompts. They are the product.

1. **No citation, no claim.** Every rendered result carries a `source_url` and
   the exact `source_excerpt` it was derived from. `TriageService` withholds
   anything uncitable and reports the count rather than hiding it.
2. **Jurisdiction is a hard filter.** Prefix matching means `GB` matches
   `GB-SHR` and never `IN-MH`. Sending someone to a program they cannot access
   wastes a trip they may not be able to afford.
3. **Crisis bypasses everything.** Suicide risk, domestic violence, child
   safety and medical emergencies are answered from `emergency_contact`
   directly - no retrieval, no model. Placeholder rows are filtered out:
   returning a half-filled record to someone in crisis is worse than nothing.
4. **Honest coverage.** A thin jurisdiction returns an explicit coverage note.
   A confident wrong answer is worse than an admitted gap.

Provenance lives on every record: `verification_status`, `last_verified_at`,
`verified_by`, `source_url`, `source_excerpt`, `confidence`, `jurisdiction`.
Features are copyable; a continuously re-verified index is not.

## Before you demo

- [ ] **Replace `V3__demo_seed.sql`.** Every row is fictional and marked
      `AI_INFERRED` at confidence `0.10` so it cannot be mistaken for real data.
- [ ] **Fill in the `VERIFY BEFORE USE` emergency contacts** by hand, from
      official sources. Never ship an invented helpline number.
- [ ] Verify a real subset by phone and set `verification_status = 'VERIFIED'`.
      "We personally verified 120 of these" is the line no other team will have.
- [ ] Deploy early. A demo that only runs on a laptop loses points.

## Notes

- The fat jar is ~170 MB because `tika-parsers-standard-package` pulls in every
  standard parser. If deploy size matters, swap it for `tika-parser-pdf-module`
  plus only the modules you need.
- `vector_store` is owned by Flyway, not Spring AI (`initialize-schema: false`),
  so the schema stays versioned. It stays empty until an embedding provider is
  configured; the hybrid query's vector term is documented in
  `ServiceSearchRepository` and is a small addition once embeddings exist.
- US data is the hardest of the three to obtain, not the easiest: the 211
  National Data Platform API is in preview and restricted to contributing 211
  organizations. Build the US index from municipal open data and plan 211 as
  upside.
