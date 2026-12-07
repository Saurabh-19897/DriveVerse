# DriveVerse

DriveVerse is an Android road trip companion for safer journeys, convoy connectivity, vehicle management, and travel planning. Phase 02 is establishing the native Android application shell and design system. Business features and cloud integrations remain phase-gated.

## Problem statement

Road trips can require several disconnected tools for route planning, coordinating a convoy, keeping vehicle information, and sharing safety updates. Switching between them can distract drivers and make coordination harder.

## Proposed solution

DriveVerse is planned as a single Android application that brings trip planning, convoy coordination, vehicle management, and travel safety features together. Any driver-facing interactions must be designed to minimize distraction.

## Project objectives

- Provide a reliable companion for planning and managing road trips.
- Help trip members coordinate and share relevant journey updates.
- Keep vehicle and trip information organized.
- Support safety-conscious, privacy-respecting experiences.
- Build a maintainable foundation that can grow by feature module.

## Technology stack

| Area | Planned technology |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3; min API 26; application ID `com.driveverse.app` |
| Architecture | MVVM and Clean Architecture |
| Authentication | Firebase Authentication |
| Cloud database | Firebase Realtime Database on Spark only |
| Crash reporting | Firebase Crashlytics |
| Local storage | Room, DataStore, JSON, and app-private files |
| Maps | MapLibre Native, OpenFreeMap tiles, OpenStreetMap data |
| Location | Android Location Services with explicit consent and adaptive updates |
| QR | ZXing |
| Notifications | Android local notifications; FCM for best-effort push |
| Voice communication | WebRTC with recorded-message fallback; no guaranteed relay or delivery |
| Distribution | Direct APK and Firebase App Distribution |
| Version control | Git and GitHub |

**Zero investment is mandatory:** Firebase Spark and Supabase Free only; no paid API, payment method, billing account, Firebase Blaze, Google Cloud billing, Firebase Cloud Functions/Storage, Google Maps APIs, SMS authentication, paid hosting, or paid dependency. Supabase Edge Functions and private Storage are owner-approved for later phases but are not configured in Phase 02. No .NET, ASP.NET Core, SignalR, or PostgreSQL.

## Repository structure

```text
android/              Android application source (Phase 02)
functions/            Reserved placeholder only; Cloud Functions are prohibited
firebase/             Firebase configuration and rules (planned)
assets/branding/      Brand assets (planned)
assets/designs/       Design assets (planned)
docs/                 Product, architecture, and delivery documentation
.github/workflows/    Workflow location reserved for a later phase
AGENTS.md             Contributor and agent development guidelines
```

## Planned features

Everything in this list is **planned and not implemented**:

- Local trip notes and vehicle records.
- Local expenses, documents, and photos.
- Consent-based trip sharing on Firebase Spark.
- Map display using MapLibre/OpenFreeMap/OSM.
- Local reminders, QR flows, authentication, and optional best-effort connectivity.

Routing, emergency alerts, reliable background tracking, and TURN-backed voice are limited or deferred; see [`docs/FEATURES.md`](docs/FEATURES.md).

## Development status

Phase 02 Android foundation and design-system implementation is in progress. No Firebase or Supabase resources, business services, or deployment pipeline have been configured.

## Prerequisites

Phase 02 Android development requires a compatible JDK and Android SDK. This environment has Java 22 but no Android Studio or SDK tools detected. Firebase and Supabase setup is not required or authorized for Phase 02; later setup must remain on Spark/Free without billing or SMS.

## Installation

After a successful local build, install the debug APK using Android platform tools. Build and installation remain environment-dependent; see `docs/development/PROGRESS.md` for verified results.

## Documentation

See the [complete documentation index](docs/README.md) for business requirements, the feature catalogue, architecture decisions, technical designs, UI/UX, security/privacy, test specifications, traceability, development workflow and deployment planning. Existing root-level documents are retained for compatibility and point to expanded canonical documents.

## Architecture overview

~~~mermaid
flowchart LR
 Android[Android: Kotlin / Compose / MVVM] --> Local[Room / DataStore / private files]
 Android --> Auth[Firebase Authentication]
 Android --> RTDB[Firebase Realtime Database: Spark, strict rules]
 Android --> Push[FCM: best effort]
 Android --> Map[MapLibre / OpenFreeMap / OSM]
 Android -. optional, quota-limited .-> Route[OpenRouteService]
 Android -. future authorized phase .-> Supa[Supabase Free]
~~~

This is the approved target architecture, not deployed functionality. Supabase Edge Functions/private Storage are approved for future authorized phases and remain unconfigured. See the [architecture decisions](docs/architecture/ARCHITECTURE_DECISIONS.md). Firebase Cloud Functions and Firebase Cloud Storage are prohibited.

## Scope and current state

The canonical catalogue contains 177 planned features across 13 modules. Nothing in it is implemented or verified. Features will not be silently removed because of free-tier limits; limited or deferred items need a documented fallback and acceptance criteria. Routing/geocoding, public map availability, emergency delivery, continuous background tracking, cloud backup and TURN-backed voice have material constraints.

Phase 01 established the documentation baseline. Phase 02 implements the Android app shell and design system only; no cloud resources or business integrations are configured in this phase.

## Free-tier and availability limits

- Firebase remains on Spark: Realtime Database currently documents 1 GB stored, 10 GB/month downloaded and 100 simultaneous connections. Limits can interrupt shared features.
- OpenFreeMap is free but provides no SLA; retain manual/no-map behavior.
- Supabase Free is approved for future phases; projects may pause after inactivity and have bounded quotas.
- FCM, SOS and emergency assistance are best effort. WebRTC without TURN cannot guarantee voice connectivity.
- No billing account, payment method, paid API or paid hosting is permitted.

See [`docs/`](docs/) for the initial requirements, architecture, data, security, roadmap, test planning, deployment, and progress documents. These documents describe intended direction, not implemented behavior.
