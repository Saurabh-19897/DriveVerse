# Architecture

**Status:** Architecture baseline for the zero-investment project. Product features remain unimplemented until separately approved.

## Non-negotiable constraints

- Use free tiers and local tools only. No paid API, hosting, billing account, credit card, or Firebase Blaze upgrade.
- Do not enable Google Cloud billing. Do not add Cloud Functions, Cloud Storage, Google Maps Platform, or paid hosting. The approved future hybrid target is Firebase Spark plus Supabase Free; neither service is configured in Phase 02.
- Never place service account credentials, signing keys, or server secrets in the Android app or repository.
- Prefer graceful local-only behavior when a free service is unavailable or at quota.

## Approved technology direction

| Concern | Choice |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3 |
| Application structure | MVVM with Clean Architecture; feature modules as justified |
| Local structured data | Room |
| Preferences | DataStore |
| Portable interchange | JSON; documents and photos remain local unless explicitly exported |
| Identity | Firebase Authentication, email/password and Google sign-in; no SMS |
| Shared trip data | Firebase Realtime Database, Spark plan only; Supabase Free for the specifically documented future data needs |
| Crash reports | Firebase Crashlytics |
| Maps | MapLibre Native Android with OpenFreeMap tiles and OpenStreetMap data |
| Device location | Android Location Services, permission-aware and adaptive |
| QR | ZXing |
| Notifications | Android local notifications; FCM only for best-effort cloud notices |
| Optional voice | WebRTC exploration with a no-cost self-hosted Coturn option and recorded-message fallback, subject to later implementation and hosting limits |
| Source control / CI | GitHub and GitHub Actions within included free quota |
| Distribution | Direct signed APK; Firebase App Distribution when available on Spark |

No .NET, ASP.NET Core, SignalR, paid PostgreSQL hosting, Firebase Cloud Functions, Firebase Cloud Storage, Google Maps/Routes/Places APIs, or SMS authentication. Supabase Free is approved only as a future target; this foundation phase does not configure it.

## Clean Architecture boundaries

- **Presentation:** Compose screens and ViewModels. UI depends on domain use cases, not Firebase SDK details.
- **Domain:** Kotlin models, use cases, validation, and repository interfaces. Keep Android and Firebase types out of this layer.
- **Data:** Repository implementations, mapping, Firebase Realtime Database adapters, Room DAOs, DataStore, and JSON import/export.
- **Platform:** Location, notification, permission, and file access adapters behind narrow interfaces.

Repositories must allow Firebase or Room implementations to be replaced without changing domain rules. Use dependency injection only when it improves testability or module boundaries; avoid unnecessary dependencies.

## Data placement and offline behavior

- Keep vehicle records, personal expenses, photos, documents, and offline trip notes local by default. Room stores queryable records; files stay in app-private storage; DataStore holds small preferences. Although JSON interchange may be considered for separately authorized data, Phase 05 explicitly excludes vehicle export/restore and cloud backup/sync.
- Firebase Realtime Database holds only the small shared state needed for trips, membership, and opt-in convoy location. Do not put photos, documents, or large histories in it.
- Queue appropriate user-initiated changes locally while offline, then reconcile on reconnection with conflict handling. Presence and live location are ephemeral and must not replay as stale updates.
- Never promise automatic cloud backup of local files in this architecture.

## Firebase and Spark design

Firebase is a managed identity/shared-data provider, not a general-purpose backend. Realtime Database access must be denied by default and scoped to the authenticated user and specific trip. A trip member may read only trip data they belong to; only the current leader may perform leader-only operations. Rules must validate ownership, shape, and allowed fields on every write. Clients must not be trusted to grant themselves membership or leader status. Design and test rules before any data is written. Supabase use in a future authorized phase requires private storage and strict row-level security with a single documented authority for each entity.

Firebase currently documents Spark Realtime Database allowances of 1 GB stored, 10 GB downloaded per month, and 100 simultaneous connections. Exceeding storage/download limits can make the app unavailable until limits reset; additional connections can be rejected. Treat these as hard ceilings, verify the current [Realtime Database limits](https://firebase.google.com/docs/database/usage/limits) and [Spark billing behavior](https://firebase.google.com/docs/database/usage/billing) before provisioning, and design with headroom. Scope listeners to the smallest path, detach listeners when screens/trips close, avoid whole-tree reads, throttle/coalesce location writes, and bound retention. Never promise scale beyond the Spark cap.

## Maps and location

MapLibre is the map client; OpenFreeMap is the planned free tile source and OpenStreetMap supplies map data. Preserve required attribution. OpenFreeMap's [public service](https://openfreemap.org/) is free but provides no SLA and may change or stop; its current [offline terms](https://openfreemap.org/tos/) limit each user-initiated download to 3,000 tiles and 50 MB, at most four parallel requests, with an identifying User-Agent. Keep maps non-critical, cache only within provider terms, and provide a no-map/manual fallback. Map display does not imply routing, geocoding, traffic, or navigation; defer those until a sustainable free option is validated.

Request foreground location only when a user enables sharing. Use adaptive intervals based on movement, battery, connectivity, and trip state. Background location needs explicit permission and is constrained by Android versions and device power management; sharing must visibly stop when the user leaves or completes a trip, signs out, or revokes consent. Do not send personal location to logs or analytics.

## Connectivity limitations

- FCM is no-cost, but delivery timing depends on platform/network conditions and is not a safety or emergency channel. Local notifications work only on that device and are subject to permission and OS scheduling.
- WebRTC direct peer connections may work when network NAT/firewall conditions allow. STUN alone cannot guarantee connectivity. The approved future design may use self-hosted Coturn only within zero-investment constraints; availability and capacity are not guaranteed. Keep recorded-message fallback local and explicit.
- Android connectivity can return late or fail. Every shared feature must show last-sync state and provide a safe offline fallback.

See [FEATURES.md](FEATURES.md) for the free, limited, and deferred feature classification. Nothing here is implemented by this architecture baseline.

> Canonical expanded documentation: [architecture/ARCHITECTURE.md](architecture/ARCHITECTURE.md). This legacy document is retained to preserve existing content.
