# DriveVerse

DriveVerse is a planned Android road trip companion for safer journeys, convoy connectivity, vehicle management, and travel planning. This repository currently contains architecture and project-foundation documentation only; application code and integrations have not been started.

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
| Android | Kotlin, Jetpack Compose, Material 3 |
| Architecture | MVVM and Clean Architecture |
| Authentication | Firebase Authentication |
| Cloud database | Firebase Realtime Database on Spark only |
| Crash reporting | Firebase Crashlytics |
| Local storage | Room, DataStore, JSON, and app-private files |
| Maps | MapLibre Native, OpenFreeMap tiles, OpenStreetMap data |
| Location | Android Location Services with explicit consent and adaptive updates |
| QR | ZXing |
| Notifications | Android local notifications; FCM for best-effort push |
| Voice communication | Optional WebRTC peer-to-peer exploration; no TURN guarantee |
| Distribution | Direct APK and Firebase App Distribution |
| Version control | Git and GitHub |

**Zero investment is mandatory:** no paid API, payment method, billing account, Firebase Blaze, Google Cloud billing, Cloud Functions, Cloud Storage, Google Maps APIs, SMS authentication, or separate backend. No .NET, ASP.NET Core, SignalR, or PostgreSQL.

## Repository structure

```text
android/              Android application source (planned)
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

**Architecture foundation updated for zero-investment constraints.** No Android application, Firebase resources, business functionality, or deployment pipeline has been created.

## Prerequisites

For this documentation phase: Git and a text editor. Future Android development requires the Android toolchain. Firebase and Google sign-in setup must be completed without billing, on Spark, and without SMS; project access/ownership is a prerequisite.

## Installation

Installation instructions are a placeholder. There is no runnable application in this phase.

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
 Android -. proposed, unapproved pending boundary review .-> Supa[Supabase Free]
~~~

This is proposed architecture, not deployed functionality. Supabase Edge Functions/private Storage remain unapproved because the project constraint prohibits a separately hosted backend. See the [architecture decisions](docs/architecture/ARCHITECTURE_DECISIONS.md). Firebase Cloud Functions and Firebase Cloud Storage are prohibited.

## Scope and current state

The canonical catalogue contains 177 planned features across 13 modules. Nothing in it is implemented or verified. Features will not be silently removed because of free-tier limits; limited or deferred items need a documented fallback and acceptance criteria. Routing/geocoding, public map availability, emergency delivery, continuous background tracking, cloud backup and TURN-backed voice have material constraints.

Phase 01 covers architecture and project-foundation documentation only. No Android application, Firebase/Supabase resources, business functionality, build pipeline or deployment has been created.

## Free-tier and availability limits

- Firebase remains on Spark: Realtime Database currently documents 1 GB stored, 10 GB/month downloaded and 100 simultaneous connections. Limits can interrupt shared features.
- OpenFreeMap is free but provides no SLA; retain manual/no-map behavior.
- Supabase Free is proposed but unapproved; projects may pause after inactivity and have bounded quotas.
- FCM, SOS and emergency assistance are best effort. WebRTC without TURN cannot guarantee voice connectivity.
- No billing account, payment method, paid API or paid hosting is permitted.

See [`docs/`](docs/) for the initial requirements, architecture, data, security, roadmap, test planning, deployment, and progress documents. These documents describe intended direction, not implemented behavior.
