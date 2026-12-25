# PostGIS and pgvector in one image: geo radius queries and vector search live
# in the same database, so there is no second datastore to operate.
#
# Base is pgvector (built on the official postgres:17 bookworm image) rather
# than postgis/postgis:17-3.5, which is still bullseye - PGDG no longer serves
# a bullseye release, so apt-get update fails there.
FROM pgvector/pgvector:pg17

RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      postgresql-17-postgis-3 \
      postgresql-17-postgis-3-scripts \
 && rm -rf /var/lib/apt/lists/*
