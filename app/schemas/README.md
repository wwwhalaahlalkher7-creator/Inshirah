# Room schemas

Room's KSP processor writes versioned schema JSON files into this directory during a successful Gradle build. Commit generated JSON snapshots whenever the database schema changes. Do not hand-edit generated schema files.


Current Room schema version: `2`. The v1→v2 migration adds `adhkar_favorites` and `tasbih_counters`; existing v1 tables and rows must remain intact. Generate and commit the version 2 JSON snapshot after a successful Android CI build.
