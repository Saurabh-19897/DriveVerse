# Features

**Status:** Feasibility assessment only; no feature is implemented.

This assessment assumes no billing account/payment method, no paid APIs or backend, and Firebase Spark only.

## Can be implemented fully on-device for free

| Feature | Approach / boundary |
| --- | --- |
| Vehicle records, maintenance notes, personal expenses | Local Room storage and user deletion. Phase 05 vehicle export/restore and cloud synchronization are not approved. |
| Trip plans and notes | Local Room records and JSON import/export; no cloud backup implied. |
| Photos and documents | App-private local files and metadata; vehicle documents have no cloud upload path and Phase 05 excludes export/share; no Firebase Storage. |
| Preferences | DataStore. |
| QR generation/scanning | ZXing; invitation QR carries an opaque short-lived token, not private trip data. |
| Local reminders | Android notifications; permission and OS delivery rules apply. |
| Map rendering client | MapLibre Native; map SDK does not charge per request. Tile-provider terms still apply. |
| GPS reading | Android Location Services; user permission, battery, OS, and device availability apply. |

## Free with important service or platform limits

| Feature | Free option | Limitation to disclose |
| --- | --- | --- |
| Email/password and Google sign-in | Firebase Authentication on Spark | No SMS. Requires project/OAuth setup without billing; verify current product terms. |
| Small shared trip/convoy state | Firebase Realtime Database on Spark | Current allowance: 1 GB stored, 10 GB/month downloaded, 100 simultaneous connections. Quota exhaustion can disable access; excess connections are rejected. Optimize listeners/writes; no scale guarantee. |
| Crash reporting | Firebase Crashlytics | No-cost mobile product; exclude personal/location data from reports. |
| Remote push messages | Firebase Cloud Messaging | No-cost, best effort only; not guaranteed or suitable for emergencies. No trusted server business logic included. |
| Beta APK distribution | Firebase App Distribution | No-cost with limits currently up to 500 testers per project and 200 per group; account/project and tester devices still required. Verify current limits. |
| Open map tiles | MapLibre + OpenFreeMap + OSM data | Public instance is free without an API key, but as-is with no SLA and may change/stop. Attribution required. Current offline limit: 3,000 tiles and 50 MB per user-started download, four parallel requests, identifying User-Agent. |
| Offline maps | Limited user-initiated OpenFreeMap downloads | Within provider terms and device storage; no full-region/route guarantee. |
| Adaptive convoy location | Android location + opt-in RTDB updates | Background permissions, battery, connectivity, Spark traffic/connections apply. Not continuous or emergency-grade. Stop on trip exit/completion/revocation. |
| GitHub Actions | Included free quota | Private-repository minutes/storage depend on account plan and usage. Keep workflows small; do not enable paid overage. |

## Defer or do not promise

| Feature | Reason / free alternative |
| --- | --- |
| Turn-by-turn routing, traffic, places search, geocoding | Google Maps/Routes/Places are prohibited. MapLibre/OpenFreeMap renders map data but does not itself provide these services. Defer until a sustainable, policy-compliant free source is validated; otherwise use manual destination notes. |
| Emergency dispatch or guaranteed SOS delivery | No backend/operator/SLA; FCM and Android scheduling are best effort. Defer automated emergency claims. Any local emergency information needs separate safety review. |
| Reliable background location or notifications | Android OEM power management, permissions, process death, Doze, and network conditions prevent guarantees. Show best-effort status and last update. |
| Reliable WebRTC voice across arbitrary networks | P2P with STUN only may fail under NAT/firewalls. TURN needs hosting/operations and is outside scope. Defer reliable voice; any prototype must clearly expose failures and never be safety-critical. |
| Cloud photo/document/expense backup | Firebase Cloud Storage is prohibited. Keep these local and provide user-controlled export. |
| Server-validated abuse controls, scheduled jobs, trusted workflows | Cloud Functions and custom backend are prohibited. Use rules-only flows only if secure; otherwise defer. |
| Production scale beyond Spark caps | Realtime Database is bounded on Spark. Keep cohort small and never imply guaranteed availability/scale. |
| Google Play publishing | Developer registration has a fee. Use direct APK or Firebase App Distribution for testing. |

## Safety and privacy conditions

Any approved location feature must require explicit per-trip consent, show sharing state, support revocation, use adaptive intervals, expose last update, and stop sharing when leaving/completing a trip or revoking permission. Document background notification, emergency, and WebRTC limitations.

> Canonical expanded documentation: [business/FEATURES.md](business/FEATURES.md). This legacy document is retained to preserve existing content.
