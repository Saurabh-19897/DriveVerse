# Architecture Decision Records

Proposed baseline dated 2026-12-06; no setup is authorized. Changes record approval and impact.

## ADR-001 — Android client
Kotlin, Compose, Material 3, MVVM and Clean Architecture: native UX and testable layers; choose SDK/toolchain in Phase 02.

## ADR-002 — Firebase Spark
Firebase Auth and RTDB Spark; FCM, Crashlytics and App Distribution only where currently no-cost. RTDB caps are hard; strict rules require emulator tests. No Firebase Functions/Storage.

## ADR-003 — Supabase proposal unresolved
Supabase Edge Functions/private Storage appear in the requested stack, but instructions prohibit a separately hosted backend. Document as unapproved/unprovisioned pending resolution. Fallback: local/manual or defer; never weaken security.

## ADR-004 — MapLibre/OpenFreeMap/OSM
Open map client/data with attribution; public service has no SLA and requires no-map fallback.

## ADR-005 — OpenRouteService
Candidate route/geocode/POI API. Verify quotas, terms, key exposure and privacy; manual route input remains.

## ADR-006 — WebRTC
Optional peer-to-peer/STUN. NAT/firewalls may block; no free TURN guarantee.

## ADR-007 — Room/DataStore
Room for structured local state, DataStore for preferences, app-private files; explicit export only.

## ADR-008 — Monorepo
Single repository for app, future config and docs. No fake source/workflows; review secrets.

## ADR-009 — Zero investment/local first
No paid APIs, billing, payment method, Blaze or paid hosting. Limits cause degradation, never automatic upgrade or silent feature deletion.
