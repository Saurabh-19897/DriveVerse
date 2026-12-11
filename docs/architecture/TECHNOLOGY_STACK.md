# Technology Stack

| Area | Choice | Rationale and constraints |
|---|---|---|
| Android | Kotlin, Compose, Material 3, MVVM, Clean Architecture, SOLID | Native Android and testable boundaries. |
| DI/async | Hilt, Coroutines, Flow | Constructor injection and lifecycle-aware state. |
| Local | Room, DataStore, app-private files | Offline records and private documents. |
| Build | Gradle Kotlin DSL, Version Catalog | Central versions. |
| Identity/shared | Firebase Auth, RTDB Spark, FCM, Crashlytics | Phase 03 adapters and rules are local; no SMS, Firebase Functions/Storage or billing. |
| Maps | MapLibre Native Android 13.7.1, OpenFreeMap, OSM | Debug map verifier; no paid Google Maps; attribution and availability limits. |
| Routing/places | HeiGIT/OpenRouteService and OpenPOIService | Server-side only; user/project caps and short-lived cache; key remains a Supabase secret; manual fallback. |
| Cloud services | Supabase Free Edge Functions (TypeScript), private Storage | Earlier Edge Function baseline passed 18/18; the updated suite awaits Deno. The private-storage/rolling-rate-limit migration defines 13 SQL assertions that remain unrun without local Supabase CLI/Docker. No live resource is linked/deployed; quotas, pauses and no SLA require local/manual fallback. |
| Voice (future phase) | WebRTC, STUN, optional no-cost self-hosted Coturn, recorded voice-message fallback | NAT and hosting availability limit connectivity; no relay or delivery guarantee. |
| Development | Android SDK/Gradle, Node/npm, Firebase Emulator Suite, Deno, optional Supabase CLI/Docker | Required tool availability and test evidence are recorded in `deployment/PREREQUISITES.md`. |
| Distribution | Debug APK, user-owned signing, App Distribution | Never store signing keys; check limits. |

No .NET, paid APIs/subscriptions, Google Cloud billing, paid hosting, Firebase Functions/Storage, SMS or payment-dependent libraries. Firebase Spark and Supabase Free are mandatory.

Android Version Catalog pins Firebase BoM 35.2.0, Google Services plugin 4.6.0, Crashlytics plugin 3.0.8, Credential Manager 1.6.0, Google ID 1.2.1 and Firebase-managed Android modules without deprecated standalone KTX artifacts. See `android/gradle/libs.versions.toml` for the complete pinned baseline.
