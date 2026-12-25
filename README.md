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
| Data | PostgreSQL 17 + PostGIS 3.7 + pgvector (one database, three retrieval modes) |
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
cp .env.example .env
docker compose up -d
mvn spring-boot:run
```

Flyway applies the schema and the demo seed on first boot. The database is
published on host port **55432**, not 5432: a native PostgreSQL service
commonly already owns 5432 and wins for localhost, which makes the app
silently authenticate against the wrong database.

Verified working on Spring Boot 4.2.1 / PostgreSQL 17.12 / PostGIS 3.7.1 /
pgvector 1.0.0: all three migrations apply, Hibernate validates every entity
mapping against the Flyway schema, and all four endpoints answer.

Pull real data in from a live Open Referral UK council feed. Ingestion is an
administrative route, so it needs the key from `.env`:

```bash
curl -s -X POST 'localhost:8080/api/v1/admin/ingest/oruk?pages=4' -H "X-API-Key: $BONHOMIE_ADMIN_API_KEY"
```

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
    oruk/    Open Referral UK council feeds, live and working
src/main/resources/db/migration/
  V1__hsds_core.sql                 HSDS core + provenance columns
  V2__indexes_geo_fts_vectors.sql   geo, full-text, vector indexes, freshness view
  V3__demo_seed.sql                 PLACEHOLDER data - replace before any demo
  V4__external_ids.sql              (source_system, external_id) for idempotent ingestion
```

## Who can call what

Only `/api/v1/admin/**` is protected, by a shared API key in an `X-API-Key`
header. Everything a person in need would touch is deliberately open.

| Route | Access | Why |
| --- | --- | --- |
| `POST /api/v1/search` | open | Someone with nowhere to sleep tonight cannot be asked to hold an account |
| `GET /api/v1/emergency` | open | Crisis escalation must never be gated |
| `POST /api/v1/services/{id}/reports` | open | A stale listing costs a wasted journey; reporting one is never gated |
| `GET /api/v1/freshness` | open | The point of the dashboard is that anyone can audit the index |
| `GET /actuator/health` | open | Liveness only; every other actuator route is denied |
| `POST /api/v1/admin/**` | API key | Writes to the index |
| anything else | denied | Unlisted routes fail closed |

Generate a key with `openssl rand -base64 32` and set `BONHOMIE_ADMIN_API_KEY`.
There is no default and no fallback: with the variable unset, every
administrative route returns 401 and the app says so once at startup. A
deployment that forgets the key loses ingestion rather than exposing it.

The key is compared in constant time, is never logged or echoed, and is refused
outright if supplied as a query parameter, since proxies, browser history and
access logs all record those in plain text.

This is a shared key, not a user system. The only administrative action is
triggering ingestion from public open-data feeds, so accounts and passwords
would add a credential store to protect without protecting anything more. Real
user accounts only become worth building when caseworkers need per-person
audit trails.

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

- [ ] **Run the ORUK ingest.** 200 real, council-verified Buckinghamshire
      services land in the index in about 13 seconds, which is the fastest way
      to stop demoing placeholders.
- [ ] **Replace `V3__demo_seed.sql`.** Every row is fictional and marked
      `AI_INFERRED` at confidence `0.10` so it cannot be mistaken for real data.
- [ ] **Fill in the `VERIFY BEFORE USE` emergency contacts** by hand, from
      official sources. Never ship an invented helpline number.
- [ ] Verify a real subset by phone and set `verification_status = 'VERIFIED'`.
      "We personally verified 120 of these" is the line no other team will have.
- [ ] Deploy early. A demo that only runs on a laptop loses points.

## Four things that will bite you

These were all found by actually booting it, and are already handled in the
repo. They are recorded because they will recur on a fresh machine.

1. **Flyway needs its starter on Boot 4.** Boot 4 split autoconfiguration into
   per-technology modules, so `flyway-core` alone does not activate Flyway. It
   fails silently: no migration runs, and the first symptom is Hibernate
   reporting a missing table. Use `spring-boot-starter-flyway`.
2. **pgvector's autoconfiguration demands an `EmbeddingModel` bean.** Anthropic
   provides none, so the context refuses to start. It is excluded in
   `application.yml`; remove that exclusion once an embedding provider is wired
   in.
3. **The PostGIS base image is still bullseye**, and PGDG no longer serves a
   bullseye release, so installing pgvector there fails. The Dockerfile starts
   from `pgvector/pgvector:pg17` (bookworm) and adds PostGIS instead.
4. **Windows JVMs report `Asia/Calcutta`**, a legacy alias PostgreSQL 17
   rejects in the connection startup packet. `main` sets the default zone to
   UTC before any connection is opened.

Two more from adding authentication, also already handled. A filter annotated
`@Component` is auto-registered with the servlet container on top of its place
in the security chain, so it runs twice; `SecurityConfig` constructs it
instead. And `sendError` dispatches to `/error`, which re-enters the security
chain, so a denied `/error` turns every deliberate status into a 401: the
route is permitted and rejections write their status directly.

Two smaller ones, already fixed: every nullable or boolean SQL parameter needs
an explicit `CAST`, or PostgreSQL fails the statement with "could not determine
data type of parameter"; and `timestamptz` must be read with `getTimestamp`,
because the driver does not support `getObject(String, Instant.class)` for it.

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
