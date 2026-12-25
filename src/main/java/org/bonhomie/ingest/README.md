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

Adapters to write, in rough order of payoff:

| Adapter | Source | Notes |
| --- | --- | --- |
| `OpenReferralUkAdapter` | Council ORUK API feeds | Already HSDS-shaped; near-zero transformation |
| `MunicipalOpenDataAdapter` | Socrata / CKAN portals | Real APIs, reliable, US fallback for 211 |
| `SchemePdfAdapter` | Government scheme PDFs | Tika extract, Claude structure, validate |
| `OverpassAdapter` | OpenStreetMap | Shelters, clinics, kitchens; global coverage |
| `HealthsitesAdapter` | healthsites.io | Health facilities, 240 countries |

`211` is intentionally not first: the National Data Platform API is in preview
and restricted to contributing 211 organizations, so it cannot be assumed.
