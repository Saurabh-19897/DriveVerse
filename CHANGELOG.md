# Changelog

## Unreleased — Phase 05 closure (2026-12-15)

- Verified the integrated Firebase Auth Emulator ownership and deletion-recovery workflow on the Samsung. Phase 05 is COMPLETE. See [final acceptance](docs/testing/PHASE_05_FINAL_ACCEPTANCE.md).

## Unreleased — Phase 05 M4 and final assessment (2026-12-15)

- Added owner-scoped vehicle history and statistics from Room v5 records.
- M4 GO; Phase 05 NO-GO. See [final acceptance](docs/testing/PHASE_05_FINAL_ACCEPTANCE.md).

## Unreleased — Phase 05 M3 runtime verification (2026-12-15)

- M3 passed for VEH-009–VEH-013. Corrected the Android v4→v5 foreign-key migration and updated the deletion-confirmation regression assertion.
- Verified 113 scoped automated checks and physical notification, lifecycle, offline and account cleanup behavior. See [M3 verification](docs/testing/PHASE_05_M3_VERIFICATION.md). Phase 05 remains IN PROGRESS and M4 requires authorization.

## Unreleased — Phase 05 M3 implementation (2026-12-15)

- Added owner-scoped service and maintenance expense CRUD, optional PUC fields, independent local reminders and Room v5 migration. Added notification permission and preference checks, revision deduplication and account cleanup.
- M3 verification is recorded in [M3 verification](docs/testing/PHASE_05_M3_VERIFICATION.md). Phase 05 remains IN PROGRESS and VEH-014 remains unauthorized.

## Unreleased — Phase 05 M2 implementation (2026-12-15)

- Added local vehicle document import, private viewing, deletion and file reconciliation. Added fuel log CRUD, compatible full-to-full mileage and canonical odometer history.
- Added Room v3→v4 migration, owner-scoped relationships and resumable vehicle/account file cleanup. M2 VEH-005–VEH-008 passed the scoped verification gates. See [M2 verification](docs/testing/PHASE_05_M2_VERIFICATION.md). Phase 05 remains IN PROGRESS.

## Unreleased — Phase 05 M1 verification (2026-12-15)
- M1 VEH-001–VEH-004 passed the scoped verification gates. Fixed account-switch state clearing and account deletion confirmation ordering; added migration, repository, validation and UI regression coverage.
- Verified local offline CRUD and restart, disposable account isolation and deletion, and relevant regressions. See [M1 verification](docs/testing/PHASE_05_M1_VERIFICATION.md). Phase 05 remains IN PROGRESS; M2–M4 are unauthorized.

## Unreleased — Phase 05 M0 approved; M1 in progress
- Recorded the approved Phase 05 product, validation, Room v3 migration, local-only security, deletion, navigation, reminder, statistics and testing specifications in `docs/technical/PHASE_05_VEHICLE_MANAGEMENT.md` and linked project documentation.
- Implemented M1 scope for VEH-001–VEH-004 only: domain validation, Room v2→v3 migration and v3 schema export, UID-scoped vehicle and initial-odometer persistence, Hilt repository wiring, garage/add/edit/detail/delete UI and Home garage integration. VEH-005–VEH-014 and M2–M4 remain unauthorized. No cloud resources or dependencies were added.
- Verification checkpoint (2026-12-15): Android JVM tests **38/38**; Android-test Kotlin compilation **PASS**; debug APK assembly **PASS**; lint **PASS** with 0 errors/7 warnings (the new Home composable modifier warning was fixed); Firebase Emulator assertions **6/6 PASS** (run 2026-12-14). The Firebase CLI returned exit 1 during cached-config cleanup after all assertions passed. Connected Room/Compose instrumentation and physical offline checks were not run because ADB did not return a device list. No Phase 05 requirement is marked PASS; M1 remains IN PROGRESS.

## Unreleased — Phase 04 authentication and profile foundation
- Final Phase 04 acceptance update (2026-12-14, before the later M1 authorization): the owner manually verified in live Firebase RTDB that Account A's original FCM registration existed before sign-out, was absent afterward, and remained absent after sign-in created a new registration under a different key. This manual result closes USR-009/USR-012; the separate exact-key instrumentation test remains NOT RUN. Together with the prior live acceptance, Google tests (3/3 unit, 3/3 instrumentation with a simulated provider exception), and account-deletion recovery (10/10), all mandatory USR-001–USR-012 criteria pass. Phase 04 is COMPLETE. At that checkpoint, Phase 05 had not started; current M1 status is recorded above.
- Added Firebase email/password registration and sign-in, email verification and reset, Google Credential Manager sign-in, session restoration and safe auth error mapping to the Profile destination.
- Added Room 1→2 migration and UID-scoped profile, notification/privacy preference, emergency-contact and deletion-job records. Account settings stay local-first; profile photos reuse the existing private-storage endpoint.
- Added current-user account deletion orchestration with reauthentication, photo/token cleanup, persisted retry phases and local cleanup recovery; sign-out clears the current Google credential state and attempts this device's notification cleanup.
- Added Android validator, auth error mapping, account-deletion failure recovery, Room migration and Compose navigation test sources; added Firebase Auth Emulator coverage. Build and test execution evidence and remaining environment limits are recorded in `docs/testing/TEST_STRATEGY.md`.
- Applied four scoped hosted Supabase migrations and deployed only `private-storage` and `provision-firebase-role` to `ncxjwirolzxdegvbywxv`; uploaded only the two required Firebase secrets through a protected temporary file. The two `rls_auto_enable()` Security Advisor findings cleared; the leaked-password warning remains with native Supabase Email disabled and Firebase third-party Auth enabled.
- Built and installed the hosted debug APK on `SM-S918B`; connected Compose navigation and Room migration tests passed 2/2. After instrumentation the app was absent from the device; cause and local app-data retention are unknown. No further device action was taken. Hosted valid-token flows and remaining app authentication/profile flows remain pending, so Phase 04 is still in progress. No Phase 05 resources were deployed.
- Converted the Profile notification preferences into a saveable animated accordion without changing notification categories or ViewModel/Room behavior. Added Compose interaction/accessibility/restoration tests and an isolated Room close/reopen persistence test. Unit tests 24/24, instrumentation compilation, lint, and live-config debug APK assembly passed; connected execution of the new tests was not run.
- Reinstalled the debug APK with `adb install -r` after confirming it was absent, launched `com.driveverse.app/.MainActivity`, and completed a signed-in physical smoke on `SM-S918B`: collapsed default, expand/collapse, eight category labels through scrolling, and permission action. No preference toggle or app-data clear was performed. APK is 75,277,789 bytes; SHA-256 `470d7e37ba592f41096026d92d29960b8399b15399b0ae277f5bbd76cdcdbbd9`. Phase 04 remains in progress.
- Final acceptance review on 2026-12-13: freshly reran Android unit tests (24/24) and local Supabase pgTAP (25/25); Deno tests remain 38/38, Firebase emulator assertions 6/6, and Phase 04 function type checks pass. Debug and unsigned release builds and secret-marker scans pass. Read-only hosted refresh shows one remaining Supabase leaked-password warning, non-applicable to the Firebase-only app login path. The app remains installed; instrumentation cause, live valid-token/photo flows and most manual acceptance criteria remain open. No cloud/configuration change or account deletion was made; Phase 04 remains in progress.
- Interactive live acceptance began on 2026-12-13. On the physical phone, signed-out Home opened without authentication and returned after a Recents swipe/relaunch. Blank registration fields and malformed email/short password were rejected locally. Live disposable registration is awaiting the owner’s private on-device entry; no live account creation or verification is yet recorded. Onboarding Skip remains inaccessible because completion is already persisted, and app data was not cleared.
- Live acceptance continued on 2026-12-13: owner completed disposable Firebase email/password registration, email verification, sign-out, and a fresh sign-in; the phone reported “Signed in”. The hosted Android-origin `provision-firebase-role` request returned HTTP 401. A local-only safe-stage diagnostic was prepared and passed Deno tests/type-check; it is not deployed pending separate authorization. No credentials, tokens or account identifiers were accessed, and no hosted resource changed.
- On 2026-12-14, after explicit owner authorization, deployed diagnostic-only version 2 of `provision-firebase-role` to `ncxjwirolzxdegvbywxv`. The gateway setting remains `verify_jwt=false`; no other function, migration, secret, setting, or IAM permission changed. A request without a Firebase Authorization header returned the generic HTTP 401. The owner's post-deployment sign-in returned 401 at sanitized stage `firebase_account_state`, before custom-claim provisioning. The deployed label groups account missing/disabled/mismatch/revocation checks. A more specific local-only classifier with regression tests passes 40/40 and is not deployed pending separate authorization.
- After explicit authorization, diagnostic-only version 3 of `provision-firebase-role` was deployed with `verify_jwt=false` preserved. The no-Bearer request returned generic 401. The owner’s sign-in returned 401 at `firebase_account_state_invalid`: UID matched; `disabled` was not explicitly true, but was not boolean false. The revocation predicate was not reached. Firebase Admin SDK allows the `disabled` response field to be omitted and defaults omission to enabled; a local fix now accepts only omission and rejects malformed or true values. Tests pass 43/43 and both Phase 04 functions type-check. `private-storage` shares the same older deployed helper, so both functions are in the proposed corrective scope. No corrective code, migration, secret, or other cloud setting has been deployed.
- Follow-up contract review confirmed Firebase Admin also accepts account lookup responses without `validSince` (no revocation boundary) and accepts `auth_time` equal to a present boundary. Local regression coverage now accepts these documented cases, continues rejecting malformed present fields, disabled users, and `auth_time` strictly before a valid boundary. Full Deno tests pass 45/45; both Phase 04 function entrypoints type-check; `git diff --check` passes. The actual hosted lookup fields remain unobserved. Corrective code is local only; separate approval is required to deploy the shared auth fix to `provision-firebase-role` and `private-storage`.
- On 2026-12-14, live acceptance also verified email auth/error handling, reset email delivery/generic UI, Google disposable-account sign-in/cancellation, offline Home/Profile, profile persistence and cross-UID isolation, privacy defaults/save without location permission, notification preference persistence/restore and UID defaults, private-photo lifecycle through deletion, and five-contact-cap enforcement with synthetic-row cleanup. After separate explicit confirmation, the disposable email/password Firebase identity was reauthenticated and deleted; the app confirmed local profile-data removal. The disposable Google identity remains. Live cross-user storage denial and independent notification-token cleanup evidence remain open; Phase 04 remains in progress.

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
