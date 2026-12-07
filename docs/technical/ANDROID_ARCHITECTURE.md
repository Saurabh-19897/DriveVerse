# Android Architecture Blueprint

**Status:** Phase 02 implementation in progress. Cloud integrations remain excluded from this phase.

## Baseline

- Native Android application using Kotlin, Jetpack Compose, and Material 3.
- MVVM presentation with Clean Architecture dependency direction: presentation → domain → data implementations; domain remains platform-independent.
- Application ID `com.driveverse.app`; minimum API 26; Kotlin, Compose, Material 3, MVVM/Clean Architecture, Hilt, Gradle Kotlin DSL, version catalog, Room, and DataStore. Compile/target SDK and exact stable tool versions are recorded by the Android build configuration.
- Keep Firebase, Supabase, maps, location, and communications integrations outside this foundation. The hybrid Firebase Spark/Supabase Free architecture is approved for later phases; no cloud resource is configured here.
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
- Inject coroutine dispatchers and adapters at boundaries. Hilt is the proposed dependency injection framework; no DI graph is implemented.
- Room is intended for structured local records when a later phase defines entities. DataStore is intended for small preferences. This foundation does not define the business schema; follow `DATABASE_SCHEMA.md` when authorized.
- Theme and onboarding preferences are candidate foundation-only settings. No persistence behavior is implemented.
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

When implementation is authorized, establish debug/release variants, `BuildConfig`, manifest, resources, launcher assets, unit/instrumentation test configurations, and lint. Record commands, environment, date, and actual results. Emulator-dependent checks must be marked not run when no device is available. No build or test is claimed by this blueprint.

## Phase 02 boundaries and prerequisites

Phase 02 authorizes Android code, Gradle files, launcher assets, tests, and documentation updates. Cloud configuration, business service integrations, and Phase 03 work remain out of scope. See `development/PROGRESS.md`, `development/ROADMAP.md`, and `deployment/PREREQUISITES.md`.
