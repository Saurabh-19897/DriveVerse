# Architecture Decision Records

Approved baseline dated 2026-12-06. Phase 03 implementation status as of 2026-12-08: local source/configuration exists; build and test evidence is tracked in `development/PROGRESS.md`; no live cloud resources are linked or deployed.

## ADR-001 — Android client
Kotlin, Compose, Material 3, MVVM and Clean Architecture: native UX and testable layers. Phase 02 pins min SDK 26, target SDK 36, compile SDK 37, and the Gradle/AGP versions in the Android project.

## ADR-002 — Firebase Spark
Firebase Auth and RTDB Spark; FCM and Crashlytics only when currently no-cost and explicitly configured. Phase 03 implements Auth/RTDB/FCM/Crashlytics adapters, default-deny RTDB rules, and own-device-token access. Trip and business paths remain locked. Debug builds use demo emulators by default; release cloud access requires explicit local opt-in and a matching registration. No Firebase Functions/Storage.

## ADR-003 — Supabase Free approved for trusted operations
The project owner authorized Phase 03 Supabase Free Edge Functions and private Storage. Local config, migration, functions and tests are implemented; no project is linked and no live resource is deployed. Functions manually verify Firebase ID token signature, issuer, audience, expiry and UID because the gateway JWT check is disabled for Firebase-token compatibility. Current endpoints are limited to trusted role provisioning, owner-only private files, quota-limited provider proxy and allowlisted self-device test notification. Defer membership operations. Degrade locally/manual on quota, pause or outage; never weaken security.

## ADR-004 — MapLibre/OpenFreeMap/OSM
MapLibre Native renders OpenFreeMap styles with OpenStreetMap/OpenRouteService attribution and a debug-only synthetic verification screen. Public map service has no SLA and requires no-map fallback.

## ADR-005 — OpenRouteService
HeiGIT's current `api.heigit.org` service paths support directions, Pelias geocoding/reverse geocoding and OpenPOIService. The proxy keeps keys server-side, validates inputs, applies provider/user budgets and short-lived per-worker memory caching; unconfigured limits fail closed. The free Standard plan is capped at the reviewed daily/per-minute limits. Manual route input remains and no road distance is fabricated.

## ADR-006 — WebRTC
Push-to-talk is approved for a later phase using WebRTC, STUN, and recorded voice-message fallback. NAT/firewalls may block. Coturn is optional only when self-hosted without cost or billing; no connectivity guarantee.

## ADR-007 — Room/DataStore
Room for structured local state, DataStore for preferences, app-private files; explicit export only.

## ADR-008 — Monorepo
Single repository for app, future config and docs. No fake source/workflows; review secrets.

## ADR-009 — Zero investment/local first
No paid APIs, billing, payment method, Blaze or paid hosting. Limits cause degradation, never automatic upgrade or silent feature deletion.
