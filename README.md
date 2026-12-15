# DriveVerse

DriveVerse is a native Android road-trip companion built with Kotlin, Jetpack Compose and Material 3. Its approved architecture is local-first, with Firebase Spark for identity and narrowly scoped shared data, and Supabase Free for trusted server operations and private files.

## Current phase

Phase 03 integration foundations are **COMPLETE as of 2026-12-11**. Phase 04 is **COMPLETE as of 2026-12-14** for USR-001–USR-012. Phase 05 remains **IN PROGRESS**. M1 and M2 VEH-001–VEH-008 passed on 2026-12-15. M3 passed for VEH-009–VEH-013 on 2026-12-15. VEH-014 requires separate authorization. See [M1 verification](docs/testing/PHASE_05_M1_VERIFICATION.md), [M2 verification](docs/testing/PHASE_05_M2_VERIFICATION.md), [M3 verification](docs/testing/PHASE_05_M3_VERIFICATION.md) and [progress](docs/development/PROGRESS.md). Firebase remains Spark and Supabase Free.

The existing private Supabase buckets are infrastructure for separately approved existing functions. Vehicle documents have no upload path: Phase 05 uses Room and, for M2 documents, app-private local files only. No Firebase Storage or Supabase vehicle/document upload, cloud backup, export/restore, or cross-device vehicle sync is approved. See [Phase 05 design](docs/technical/PHASE_05_VEHICLE_MANAGEMENT.md).

The current Android application ID is `com.driveverse.app` (min API 26, target API 36, compile API 37). Phase 04 provides Firebase email/Google authentication and a Profile destination backed by UID-scoped Room profile, notification, privacy and emergency-contact records. Profile photos reuse the existing owner-checked private-storage function. RTDB allows only a user's own device-token records; all trip and business paths remain locked. Phase 04 implementation, deployment and test evidence is tracked in [development progress](docs/development/PROGRESS.md) and [cloud configuration](docs/deployment/CLOUD_CONFIGURATION.md).

## Zero-investment limits

- Firebase must stay on Spark; Supabase must stay on Free.
- No paid API plan, billing account/payment method, Firebase Blaze, Google Cloud billing, paid hosting, Firebase Cloud Functions/Storage, SMS authentication or Google Maps APIs.
- MapLibre uses OpenFreeMap/OSM. Public map availability has no SLA.
- HeiGIT/OpenRouteService requests go through a Supabase Edge Function, require a server-held key and configured account limits, and can fail on quota, network, project pause or provider outage.
- FCM and crash reporting are optional, best effort and disabled unless the local project configuration explicitly opts them in. They are not safety or emergency channels.
- Supabase Free has bounded quotas and may pause inactive projects. Keep local/manual behavior available.

## Local setup

1. Install JDK 21 (the Gradle daemon toolchain configured by the repository), Android SDK (API 37), Node.js/npm and Firebase CLI. Install Deno for Edge Function tests; Docker and Supabase CLI are needed only for local Supabase database/storage services.
2. Copy `android/local.properties.example` to `android/local.properties` and set the local SDK path. Do not overwrite an existing local file. The root `.env` is not read by Gradle; copy only the public Firebase IDs/RTDB URL, Supabase URL/ref/publishable key and map style URL to Android properties when needed. Keep Firebase emulator mode enabled for development.
3. Provide a matching `android/app/google-services.json` only when available. It is ignored by Git. Debug uses the `demo-driveverse` Auth/RTDB emulators by default; release Firebase stays disabled unless `firebase.useLive=true`, `firebase.useEmulators=false`, and the configured project ID matches the registration.
4. Install rules-test dependencies and run the Firebase emulator suite from `firebase/`:

   ```powershell
   npm install
   npm test
   ```

5. Run Supabase Edge Function unit tests from `supabase/` with Deno:

   ```powershell
   deno task test
   ```

6. Start Supabase locally only when Docker/compatible runtime is available:

   ```powershell
   supabase start
   supabase functions serve --env-file supabase/functions/.env
   ```

   Copy `supabase/.env.example` to `supabase/functions/.env` for local custom function values. Do not reset a local database that may contain data. Supabase supplies its URL and server credentials to the function runtime. Keep privileged values blank until safely provisioned; never commit the real file. The root `.env` is not loaded automatically.

7. From `android/`, build and verify with PowerShell commands `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` or `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` on macOS/Linux.

Firebase, Supabase and ORS secret values are not present in the repository. `OPENROUTESERVICE_API_KEY`, `FIREBASE_SERVICE_ACCOUNT_JSON`, `FIREBASE_DEV_UIDS` and ORS daily caps belong in the trusted Supabase Edge Function environment. Supabase provides `SUPABASE_URL` and its server credential automatically. Android may contain only Firebase client configuration, the Supabase publishable key, URL/project reference and public map style URL.

## Implemented Phase 03 scope

- Firebase Auth repository and Credential Manager Google ID-token adapter; optional Supabase authenticated-role claim provisioning remains trusted-server-only.
- RTDB connection/token data source, root-default-deny rules and emulator tests.
- FCM service, hashed device-token key, notification channels/parser/router, and notification opt-in preferences. Test sends are limited to allowlisted users and their own tokens.
- Crashlytics adapter with diagnostic collection off by default and safe exception reporting.
- MapLibre reusable Compose component, OpenFreeMap style, legal attribution and a debug-only synthetic map screen.
- Firebase-token-verified Supabase Edge Functions for server role provisioning, private files, routing/geocoding/POIs, and allowlisted test notifications.
- Private Storage buckets for profile photos, vehicle documents/images, trip memories and voice messages; direct client access is denied by a restrictive policy.
- Per-user/project rate limits, bounded request/response bodies, short-lived in-memory route-result caching and provider failure mapping.

These are integration foundations, not complete product features or fully verified live services. The recorded Deno suite passes 30/30; Firebase emulator rules passed 5/5, local pgTAP passed 13/13, and Android unit tests passed 12/12. All four Edge entrypoints type-check; Android lint and debug assembly passed. Local Functions served with the explicit env file, and local PostgREST access succeeded. The local service-account value is unusable, so effective IAM, authenticated live Firebase and FCM remain unverified. Remote DNS prevented refreshed hosted checks; no remote migration/function is deployed. See [development progress](docs/development/PROGRESS.md) and [prerequisites](docs/deployment/PREREQUISITES.md) for exact evidence and limits.

## Documentation

The canonical documentation index is [docs/README.md](docs/README.md). Product Feature IDs remain in [docs/business/FEATURES.md](docs/business/FEATURES.md), and implementation state is recorded in [docs/development/PROGRESS.md](docs/development/PROGRESS.md). Root-level legacy documents are preserved and link to their canonical versions.
