# Database schema

**Status:** Schema principles only; no Firebase resources or rules are configured.

## Data placement

- Local Room: vehicle records, maintenance notes, personal expenses, trip notes, and local-only user data.
- App-private files: documents and photos; explicit user-controlled export only.
- DataStore: small preferences.
- JSON: deliberate import/export only for separately authorized scopes; Phase 05 explicitly excludes vehicle export/restore and cloud backup.
- Firebase Realtime Database on Spark: minimal shared trip metadata, member roles, and consented short-lived convoy location only.

Do not store photos, documents, or large histories in Firebase. Define retention and remove stale location data. Cloud Functions and Cloud Storage are prohibited.

## Candidate shared paths (not yet approved)

`/trips/{tripId}` may hold bounded metadata and leader UID; `/trips/{tripId}/members/{uid}` may hold membership/role; `/trips/{tripId}/locations/{uid}` may hold only the consenting member's current coarse/short-lived location and update time. Final paths must be checked against Realtime Database rule behavior and query/index needs before implementation.

## Required schema and rules decisions

Before writing data, specify field types, stable IDs, ownership, access rules, validation, maximum sizes, indexing, retention, and deletion. Rules must default-deny, verify Firebase Auth UID membership for each trip, restrict writes to the member's own fields, and enforce leader-only operations. Client-supplied role or leader fields must not grant authority. Design invite and leadership-transfer flows only if they can be secured with rules alone; otherwise defer.

Location data must be minimized, consent-based, revocable, excluded from logs, and removed when sharing ends or a trip is left/completed. Test read/write denials with the Firebase Emulator Suite before any production use. Re-check current Spark quota limits and design with headroom.

> Canonical expanded documentation: [technical/DATABASE_SCHEMA.md](technical/DATABASE_SCHEMA.md). This legacy document is retained to preserve existing content.
