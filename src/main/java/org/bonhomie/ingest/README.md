# Ingestion

The pipeline that turns anything into HSDS:

```
Tika / jsoup / Playwright   ->  extract   (deterministic)
Claude + JSON-schema tool   ->  structure (probabilistic)
json-schema-validator       ->  validate  (deterministic)
Postgres                    ->  persist
```

The model is sandwiched between two reliable layers, so malformed output is
rejected rather than stored. Every record written must carry `source_url`,
`source_excerpt` and `jurisdiction`, or the search layer will withhold it.

## Built: `oruk`

Open Referral UK council feeds. No model in the loop at all: a council feed is
already structured, so this adapter is pure mapping, which makes it the right
first adapter and a useful control for the ones that follow.

Configured feed is Buckinghamshire Council's family information service
(`bonhomie.ingest.oruk` in `application.yml`). Live, 3,798 services,
republished daily.

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/admin/ingest/oruk?pages=4"
```

Verified against the live feed: 200 services ingested from 4 pages, 0 failures,
3 withheld for having no description to cite. Re-running changes no counts.

What a run produces, per 200 services: 98 organizations, 197 locations all with
coordinates, 221 phone numbers, 545 schedules, 282 eligibility rules derived
from age bands, and 159 taxonomy terms.

### What this adapter taught us

Worth knowing before writing the next one.

- **ORUK v1 is not HSDS 3.x.** Councils publish a profile with local extensions
  (age bands, SEND needs, local offer). Map what the feed asserts; do not
  pretend it is canonical HSDS.
- **One payload, two naming conventions.** The pagination envelope is camelCase
  while the records inside are snake_case, so `Oruk.Page` pins its property
  names explicitly and boxes its fields.
- **GeoJSON is longitude first.** Getting this wrong does not throw. It
  relocates every service and proximity search silently returns nothing useful.
  There is a regression test for exactly this.
- **Flush before writing children.** Parents go through JPA, child rows through
  `JdbcClient`, and Hibernate defers inserts until flush, so foreign keys fail
  inside the same transaction without an explicit `saveAndFlush`.
- **Per-record transactions need a separate bean.** `@Transactional` is applied
  by a proxy, so a self-invoked method on the same bean silently gets no
  transaction.
- **Not every record is citable.** Three of 200 Buckinghamshire services carry
  no description. They are ingested, then withheld from search. That is the
  honest outcome: a real gap in a real feed, visible rather than papered over.
- **`horizon` is left null.** Nothing in an ORUK feed states urgency, and
  guessing it risks mixing a crisis service into long-term provision, which is
  the one thing triage exists to prevent.

## Adapters still to write

| Adapter | Source | Notes |
| --- | --- | --- |
| `MunicipalOpenDataAdapter` | Socrata / CKAN portals | Real APIs, reliable, the practical US route |
| `SchemePdfAdapter` | Government scheme PDFs | Tika extract, Claude structure, validate; the first adapter needing a model |
| `OverpassAdapter` | OpenStreetMap | Shelters, clinics, kitchens; global coverage |
| `HealthsitesAdapter` | healthsites.io | Health facilities, 240 countries |

`211` is intentionally absent: the National Data Platform API is in preview and
restricted to contributing 211 organizations, so it cannot be assumed.
