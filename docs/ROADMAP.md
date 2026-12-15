# Roadmap

**Status:** Planning only. Each future phase requires explicit authorization. Preserve the zero-investment constraint throughout.

## Phase 01 — Repository foundation

Repository structure, initial documentation, and local `main` / `develop` branches are present. GitHub hosting/push remains a prerequisite because no remote is configured.

## Phase 02 — Zero-cost foundation and design (recommended next)

- Confirm GitHub owner/repository and free account limits; keep private repository Actions within included minutes and storage.
- Confirm Android application ID, minimum supported Android version, Firebase project ownership, region, and Google sign-in setup without enabling billing.
- Define architecture decisions, threat model, consent/location flows, retention rules, local data model, and Realtime Database schema/rules plan.
- Verify current Firebase Spark quotas and OpenFreeMap terms; define low-usage budgets and local-only fallback behavior.
- Create project/build skeleton only after implementation is authorized; do not provision paid resources.

## Phase 03 — Hybrid cloud integration foundation

Phase 03 is **COMPLETE as of 2026-12-11** for the approved local integration foundation. Recorded Deno, Edge Function type-check, pgTAP, Firebase emulator and staged Android build/unit/lint checks passed. Live service-account/IAM verification, refreshed hosted plan checks, remote connectivity and intended-device FCM delivery remain unverified. Live deployment and Phase 04 business functionality remain gated; see the canonical [development roadmap](development/ROADMAP.md) and [progress tracker](development/PROGRESS.md).

## Phase 04 — Identity and shared trips (Spark constrained)

When authorized: Firebase email/password and Google sign-in; security rules first; minimal trip/member data; explicit consent and opt-in location sharing. Test quota-conscious listeners and reconnect behavior. No Cloud Functions or Cloud Storage.

## Phase 05 — Approved local-first features

Approved Phase 05 M0 is local-first vehicle management. M1 is authorized only for VEH-001–VEH-004 (multiple vehicle CRUD, car/motorcycle profiles, specifications, registration and insurance) using Room with Auth UID isolation. Later approved VEH requirements remain out of scope until separately authorized. Vehicle documents, if implemented in a later approved milestone, are app-private local files only. The existing private cloud buckets do not authorize a vehicle upload route. JSON export/import and QR invitations are not Phase 05 scope. See canonical [Phase 05 design](technical/PHASE_05_VEHICLE_MANAGEMENT.md).

## Phase 06 — Maps, notifications, and optional connectivity

When authorized: MapLibre/OpenFreeMap display and compliant attribution; Android local notifications; FCM best-effort messages if justified; experimental direct WebRTC only if it works without a paid relay. Defer navigation guarantees, emergency alerts, and TURN-reliant calling.

## Phase 07 — Validation and free distribution

Use local builds/tests first. Add only lightweight GitHub Actions within included free quotas. Distribute signed APKs directly or use no-cost Firebase App Distribution. Do not require Play Store fees, paid testers, or account billing.

## Release gates

- No billing or paid dependency is required by setup or runtime.
- Firebase remains Spark, and tests verify database access restrictions.
- Location consent, revocation, trip exit/completion, and stale-data behavior are validated.
- Offline, reconnect, permission denial, quota exhaustion, and provider outage behaviors are documented and tested.
- Background notifications, emergency limitations, and WebRTC failure modes are clearly stated.

> Canonical expanded documentation: [development/ROADMAP.md](development/ROADMAP.md). This legacy document is retained to preserve existing content.
