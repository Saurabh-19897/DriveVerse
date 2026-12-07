# Technology Stack

| Area | Choice | Rationale and constraints |
|---|---|---|
| Android | Kotlin, Compose, Material 3, MVVM, Clean Architecture, SOLID | Native Android and testable boundaries. |
| DI/async | Hilt, Coroutines, Flow | Constructor injection and lifecycle-aware state; verify versions before coding. |
| Local | Room, DataStore, app-private files | Offline records and private documents. |
| Build | Gradle Kotlin DSL, Version Catalog | Central versions. |
| Identity/shared | Firebase Auth, RTDB Spark, FCM, Crashlytics, App Distribution | No-cost options; no SMS, Firebase Functions/Storage or billing. |
| Maps | MapLibre Native, OpenFreeMap, OSM | No paid Google Maps; attribution/availability limits. |
| Routing/places | OpenRouteService candidate | Verify quota, key and privacy; manual fallback. |
| Cloud services (future phase) | Supabase Free Edge Functions (TypeScript), private Storage | Owner-approved trusted operations and private files; no resources in Phase 02; quotas, pauses and no SLA require local/manual fallback. |
| Voice (future phase) | WebRTC, STUN, optional no-cost self-hosted Coturn, recorded voice-message fallback | NAT and hosting availability limit connectivity; no relay or delivery guarantee. |
| Development | Android Studio, GitHub Actions, Firebase Emulator Suite, Supabase CLI | Recheck free quotas; nothing configured in Phase 01. |
| Distribution | Debug APK, user-owned signing, App Distribution | Never store signing keys; check limits. |

No .NET, paid APIs/subscriptions, Google Cloud billing, paid hosting, Firebase Functions/Storage, SMS or payment-dependent libraries. Firebase Spark and Supabase Free are mandatory.
