# Software Requirements Specification

**Status:** Initial planning placeholder. Requirements below are proposed and require refinement before implementation. The mandatory operating constraint is zero investment: Firebase Spark only, no billing/payment method, no paid APIs, and no separately hosted backend.

## Purpose

DriveVerse is planned as an Android road trip companion for trip planning, convoy coordination, vehicle management, and travel safety.

## Scope

The anticipated product includes a Kotlin Android client, Firebase Authentication and Spark Realtime Database, local-first records, best-effort push notifications, MapLibre/OpenFreeMap map display, and optional WebRTC peer-to-peer exploration. No application or cloud resources are implemented in this phase. Cloud Functions, Cloud Storage, Google Maps APIs, SMS auth, and reliable TURN-backed voice are excluded.

## User needs

- Organize trip notes and vehicle information locally.
- Coordinate with other trip members within Spark quota and connectivity limits.
- Receive non-emergency journey updates where platform delivery permits.
- Use the product without unnecessary distraction while driving.

## Quality requirements to define

Security, privacy, availability, performance, accessibility, supported Android versions, and offline behavior must be specified before implementation.

Routing/geocoding, emergency delivery, uninterrupted background tracking, and production scale beyond free-tier caps are not promised; see [FEATURES.md](FEATURES.md).

## Open decisions

- Target users, supported regions, and minimum Android version.
- Detailed functional and non-functional acceptance criteria.
- Location sharing consent, retention, and deletion behavior.

> Canonical expanded documentation: [technical/SRS.md](technical/SRS.md). This legacy document is retained to preserve existing content.
