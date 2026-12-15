# Android Architecture Blueprint

Phase 05 M4 adds an owner-scoped Room snapshot repository, a history ViewModel and an accessible Compose dashboard. The dashboard observes source invalidations and opens existing record sections.

**Status:** Phase 02 Android foundation is present. Phase 03 Firebase/Supabase/map/provider adapters and local configuration are implemented; Android unit tests, lint and debug assembly passed. Supabase SQL and live-service checks remain pending; no live cloud resources are deployed.

## Baseline

- Native Android application using Kotlin, Jetpack Compose, and Material 3.
- MVVM presentation with Clean Architecture dependency direction: presentation → domain → data implementations; domain remains platform-independent.
- Application ID `com.driveverse.app`; minimum API 26; Kotlin, Compose, Material 3, MVVM/Clean Architecture, Hilt, Gradle Kotlin DSL, version catalog, Room, and DataStore. Compile/target SDK and exact stable tool versions are recorded by the Android build configuration.
- Firebase/Supabase/map/notification SDK details stay inside integration and data layers. The hybrid Firebase Spark/Supabase Free architecture is mandatory; current cloud source/configuration is local only.
- Phase 04 adds Firebase email/password and Google credential flows through `AuthRepository`/`FirebaseAuthRepository`; `AccountViewModel` owns UI state. UID-scoped Room profile/preferences/contact data uses `UserAccountRepository`; local edits remain available without network.
- Account deletion is orchestrated by `AccountDeletionCoordinator`: reauthentication happens at the presentation boundary, the coordinator removes the known private photo and device-token record before Firebase identity deletion, then deletes UID-owned Room rows transactionally. A persisted retry phase supports recovery without accepting a caller-supplied UID.
- **Approved Phase 05 M1 boundary:** local-only Room vehicle CRUD for VEH-001–VEH-004. Add a v2→v3 migration, UID-scoped `VehicleRepository`, domain validation and initial odometer history row; derive UID from active `AuthRepository`, not navigation. Extend account deletion by profile-FK cascade while preserving the Phase 04 recovery saga. No vehicle RTDB/Storage/Supabase route or sync. M1 does not implement documents, fuel, service, reminders, expenses or statistics. Detailed field/schema/navigation criteria are in [PHASE_05_VEHICLE_MANAGEMENT.md](PHASE_05_VEHICLE_MANAGEMENT.md).
- Keep local-first data and zero-investment constraints. Do not add billing, paid dependencies, Cloud Functions, Cloud Storage, SMS, or Google Maps APIs.

## Proposed source boundaries

Start as a modular monolith with a small number of Gradle modules only where the boundary provides independent ownership or build value. Keep feature responsibilities package-separated; do not create empty classes or modules solely to mirror the full product catalogue.

```text
com.driveverse.app
  app/                 Application entry point, app graph, root navigation
  core/
    common/            Result/error types, dispatchers, formatting, validation
    model/             Platform-free shared value types
    domain/            Use cases and repository contracts
    data/               Local adapters and repository implementations
    database/           Room database foundation, no premature business schema
    datastore/          Small preferences such as theme and onboarding status
    navigation/         Typed destinations and navigation policy
    ui/                 Shared state and accessibility helpers
    designsystem/       Theme tokens, typography, shapes, reusable Compose UI
    testing/            Test fixtures and fakes, when tests are added
  feature/
    home/ auth/ profile/ vehicles/ trips/ convoy/ tracking/
    milestones/ pitstops/ communication/ emergency/ expenses/
    memories/ achievements/ settings/
```

This is a proposed package map, not a declaration that these packages or features exist. Extract a feature into its own Gradle module only when dependency boundaries and build ownership justify it. Platform/provider adapters must not leak Android, Firebase, or vendor SDK types into domain contracts.

## Application foundation boundaries

- Compose screens render immutable UI state and emit user actions. ViewModels expose lifecycle-aware `StateFlow`; coroutine work follows lifecycle cancellation.
- Represent loading, content, empty, offline, permission-denied, stale, and recoverable-error states explicitly. Use typed operation results rather than swallowed exceptions.
- Hilt is implemented. Phase 03 bindings provide Firebase Auth/RTDB, ConnectivityMonitor, notification router/preferences, Edge Function route/place/storage adapters and map configuration.
- Room migration `1 -> 2` stores Phase 04 UID-scoped profile, notification category, privacy, emergency-contact and account-deletion records. DataStore retains app-level theme/onboarding preferences.
- Logging must exclude credentials, tokens, precise location, contacts, documents, and runtime user data.
- Permission and connectivity abstractions do not themselves request location or start network services. Location requires explicit trip-scoped consent and must stop on exit, completion, or revocation.
- Realtime Database access must wait for strict authenticated, trip-member-specific rules and leader-only permissions to be validated. Client UI state is never authorization.

## Presentation and design system

The design system centralizes semantic color, spacing, type, shape, and motion tokens; reusable components support accessibility semantics and state previews. Follow `design/UI_UX_GUIDELINES.md` and its approved DriveVerse palette.

Support system/light/dark themes, scalable text, at least 48dp touch targets, content descriptions, edge-to-edge insets, and reduced motion. Emergency and push-to-talk affordances, if shown in a future preview, must be clearly nonfunctional and must not imply dispatch or communication.

## Navigation boundary

Use one central typed route model with explicit argument types and state restoration. The primary destinations are Home, Vehicles, Trips, Convoy, and Profile. Keep deep links and QR payloads untrusted; they cannot grant membership or bypass authentication/authorization. Navigation guards are future integration points, not fake authentication.

## Build, dependency, and verification policy

Pinned dependency versions are defined in `android/gradle/libs.versions.toml`. They were selected from official stable release and compatibility documentation. Recheck them when upgrading; avoid dynamic versions and unnecessary dependencies.

Phase 02 established the debug/release variants, `BuildConfig`, manifest/resources, unit/instrumentation test configurations and lint. Phase 03 updated the cloud adapters and dependencies. On 2026-12-09, Android debug assembly, 12 unit tests, lint and APK secret scanning passed in a staged writable checkout; OneDrive denied build outputs in the project checkout. Instrumentation tests were not run because no AVD/device is configured. See `development/PROGRESS.md` and `deployment/PREREQUISITES.md` for the exact environment and limitations.

## Phase 03 integration boundaries and prerequisites

Phase 04 is complete for USR-001–USR-012. Phase 05 remains IN PROGRESS. M1 VEH-001–VEH-004 passed on 2026-12-15. M2 VEH-005–VEH-008 use UID-scoped Room v4 records and app-private document files. M3 is authorized for VEH-009–VEH-013. VEH-014 remains unauthorized. Debug Firebase defaults to demo emulators; release Firebase remains disabled until explicit local opt-in and matching registration. No remote deployment is authorized. See [M1 verification](../testing/PHASE_05_M1_VERIFICATION.md).
