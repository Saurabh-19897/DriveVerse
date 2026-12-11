# Changelog

## Unreleased — Phase 03 hybrid cloud integration foundation
- Added Firebase Auth/RTDB/FCM/Crashlytics Android adapters, emulator-only development defaults, root-deny RTDB rules and emulator authorization tests.
- All four Edge Function entrypoints pass `deno check`. Fixed strict Deno typing for route rate-limit scopes and private-storage upload `BodyInit` without changing request authorization or upload bytes.
- Added Supabase Edge Functions with manual Firebase ID-token verification, private Storage proxying, bounded provider requests, usage limits and Deno tests. Extracted the route handler behind injectable auth, limiter, environment and fetch boundaries so daily/per-minute enforcement, cache expiry and sanitized upstream 429 behavior are tested without live provider calls.
- Added the private-bucket and rate-limit migration with 13 pgTAP security assertions; all passed against the local Supabase stack.
- Added MapLibre/OpenFreeMap UI integration and server-side HeiGIT/OpenRouteService request adapters with attribution and quota-aware failure behavior.
- Verification on 2026-12-09: Deno 26/26, local pgTAP 13/13, Firebase emulator rules 5/5, Android unit tests 12/12, debug assembly, lint, local Functions serving, and local PostgREST table access passed. The staged APK and generated BuildConfig contained no server-only credential fields or configured ORS key. OneDrive denied build outputs in the repository, so Android verification used a staged writable checkout.
- Local environment checks found the public Android configuration consistent with target project `driveverse-2bc26`, and local daily caps within configured maxima. Docker/Supabase local stack was started without resetting or deleting volumes. The Edge environment's Firebase service-account JSON is an empty object; IAM identity, required effective permissions and inherited grants are unverified. Outbound DNS prevented refreshing remote Firebase/Supabase checks; a physical development device and live FCM delivery are pending. Firebase Spark/Supabase Free were last confirmed read-only earlier the same day. No remote cloud resource was deployed or changed; Phase 04 remains out of scope.

## Unreleased — Phase 02 architecture documentation review
- Expanded the Android architecture blueprint with proposed boundaries, phase limits, and implementation prerequisites.
- Recorded unresolved navigation and visual-token differences for owner resolution before implementation.
- No Android code, dependencies, cloud resources, builds, or tests were added or run.

## Unreleased — Phase 02 authorization
- Project owner approved the Android application ID, API 26 minimum, five primary destinations, brand palette, and Firebase Spark/Supabase Free hybrid target.
- Updated phase rules to authorize Android foundation work only; cloud setup and business features remain future phases.

## Unreleased — Phase 02 Android foundation
- Added a Gradle Android application with Kotlin, Jetpack Compose, Material 3, Hilt, Room, and DataStore foundations.
- Added shared theme/components, five-tab navigation, onboarding, preview-data screens, theme persistence, and formatting/validation utilities.
- Added unit and instrumentation tests. Debug assembly, unit tests, lint, and instrumentation source compilation passed; no emulator/device was available to execute instrumentation tests.
- Updated canonical and legacy documentation to reflect Phase 02 completion and the approved future Firebase Spark/Supabase Free target. No cloud resources were configured.

## Unreleased — Phase 01 documentation baseline
- Established proposed product, architecture, security, free-tier and feature-traceability documentation.
- No business functionality, cloud resource, credential, build or deployment was created.
