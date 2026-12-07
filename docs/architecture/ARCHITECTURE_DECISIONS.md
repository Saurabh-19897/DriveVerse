# Architecture Decision Records

Approved target baseline dated 2026-12-06; implementation remains phase-gated. Record changes and impact.

## ADR-001 — Android client
Kotlin, Compose, Material 3, MVVM and Clean Architecture: native UX and testable layers. Phase 02 pins min SDK 26, target SDK 36, compile SDK 37, and the Gradle/AGP versions in the Android project.

## ADR-002 — Firebase Spark
Firebase Auth and RTDB Spark; FCM, Crashlytics and App Distribution only where currently no-cost. RTDB caps are hard; strict rules require emulator tests. No Firebase Functions/Storage.

## ADR-003 — Supabase Free approved for trusted operations
The project owner approved Supabase Free Edge Functions and private Storage as part of the hybrid architecture. Keep use phase-gated, no billing, and no paid scale-out. Functions verify Firebase ID token signature, issuer, audience and expiry, then enforce trip membership/role. Storage stays private and applies ownership/membership policy. No service resources are configured in Phase 02. Degrade locally/manual on quota, pause, or outage; never weaken security.

## ADR-004 — MapLibre/OpenFreeMap/OSM
Open map client/data with attribution; public service has no SLA and requires no-map fallback.

## ADR-005 — OpenRouteService
Candidate route/geocode/POI API. Verify quotas, terms, key exposure and privacy; manual route input remains.

## ADR-006 — WebRTC
Push-to-talk is approved for a later phase using WebRTC, STUN, and recorded voice-message fallback. NAT/firewalls may block. Coturn is optional only when self-hosted without cost or billing; no connectivity guarantee.

## ADR-007 — Room/DataStore
Room for structured local state, DataStore for preferences, app-private files; explicit export only.

## ADR-008 — Monorepo
Single repository for app, future config and docs. No fake source/workflows; review secrets.

## ADR-009 — Zero investment/local first
No paid APIs, billing, payment method, Blaze or paid hosting. Limits cause degradation, never automatic upgrade or silent feature deletion.
