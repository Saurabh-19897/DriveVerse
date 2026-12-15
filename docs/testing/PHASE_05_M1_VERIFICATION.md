# Phase 05 M1 verification — 2026-12-15

## Decision

**M1: GO for closure of VEH-001–VEH-004.** Phase 05 remains **IN PROGRESS**. VEH-005–VEH-014 and M2–M4 remain **NOT STARTED** and require separate owner authorization. M2 has a documented design and the M1 data and cleanup foundation; no M2 implementation is authorized by this assessment.

## Environment and safety

Physical device: Samsung SM-S918B, Android API 36, authorized and responsive. ADB: Android SDK `platform-tools/adb.exe`, version 37.0.0, server `127.0.0.1:5037`. Android builds used Gradle 9.4.1 and Android Studio JBR 21, with cached dependencies and `--offline`.

The device ran a separate application ID, `com.driveverse.app.m1verify1215`, and its matching test package. Its application source matched the workspace revision under test; only the temporary package/configuration and demo harness differed. Firebase Auth pointed to the local `demo-driveverse` emulator through an ADB reverse on port 9099. Room tests used synthetic UIDs and isolated databases. The lifecycle test checked the demo package, emulator project and disposable identity before deletion. No live Firebase or Supabase resources were changed and no existing user account or application data was deleted.

## Results

Final distinct primary checks: **72 passed, 0 failed, 0 not run** (39 Android JVM tests, 27 Android instrumentation tests, 6 Firebase Emulator assertions). A separate demo UI sign-out setup check passed; the offline restart check was repeated after connectivity returned. These counts describe the final selected checks, not the number of earlier attempts. Build and lint are gates, not test counts.

| Check | Execution and result |
|---|---|
| Android JVM | `:app:testDebugUnitTest`: 39/39, no failures, errors or skips. Includes 7 vehicle validator tests and 10 account deletion recovery tests. |
| Build and lint | `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, `:app:lintDebug`: successful. Lint: 0 errors, 7 warnings in existing platform call sites. |
| Room migration | `UserAccountMigrationTest`: 3/3 on device. Actual v2→v3 migration retained foundation metadata, profile, contacts, notification/privacy preferences and a pending deletion journal. Schema checks, owner foreign keys, invalid rows, transaction rollback and selective cascade deletion passed. |
| Vehicle repository | `RoomVehicleRepositoryTest`: 7/7 on device. Covers duplicate names, car and motorcycle, initial odometer, selective edit/delete, complete optional fields, maximum values, invalid input without partial rows, signed-out denial, foreign IDs, direct account switch and database reopen. |
| Vehicle UI | `VehicleScreensTest`: 7/7 on device. Empty/list and Home callbacks, applicable fields, validation feedback, unavailable/foreign detail state and delete confirmation. |
| Phase 02–04 connected regressions | `DriveVerseNavigationTest` 1/1; `NotificationPreferencesAccordionTest` 2/2; `NotificationPreferencesPersistenceTest` 1/1; `GoogleClientIdFallbackTest` 3/3. The existing JVM suite also covers auth mapping, account inputs, navigation destinations, notification payloads and deletion recovery. |
| Demo offline workflow | `M1DemoOfflineWorkflowTest` 2/2. With Wi-Fi and mobile data off and no active default network, created a car and motorcycle, viewed details, edited and deleted the car, then force-stopped and reopened the app. The motorcycle remained. `verifyAfterRestart` passed again after the owner restored connectivity. |
| Demo account lifecycle | `M1DemoLifecycleTest#isolatedAccountSwitchAndDeletion` 1/1. Through the UI, A created a vehicle with an initial reading; sign-out hid A; B could not see A and created its own vehicle; returning to A restored A's records. Deleting only A's disposable emulator identity removed A's profile, vehicles and readings; B's vehicle and reading remained and displayed after B signed in. |
| Firebase Emulator | Auth test 1/1 and RTDB rules tests 5/5. The RTDB run used `firebase emulators:exec --project demo-driveverse-rules --only database` with `npm --prefix firebase run test:rules:unit` and exited successfully. No vehicle cloud path was added. |
| Privacy check | Source review found no vehicle logging, analytics, crash-reporting or notification calls. A process-scoped device log inspection found 0 occurrences of the synthetic registration and policy markers used by the round-trip test. M1 produces no vehicle notification payload. |

Instrumentation was executed with `adb -H 127.0.0.1 -P 5037 shell am instrument -w -r -e class <class-or-method> com.driveverse.app.m1verify1215.test/androidx.test.runner.AndroidJUnitRunner`; results were checked for the runner's `OK` count, not just the ADB exit code. The class names above identify the durable tests; the two `M1Demo` classes were temporary emulator-only harnesses. The owner manually toggled network connectivity for the offline check. No sync or cloud restore was expected.

The Android gates used `gradle --offline --no-build-cache --max-workers=1 -p android :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` (tasks were run in separate invocations). Auth assertions ran with `node --test firebase/tests/auth.emulator.test.cjs` against the local Auth emulator. RTDB used `firebase --config <temporary-rules-config> emulators:exec --project demo-driveverse-rules --only database "npm --prefix firebase run test:rules:unit"`. The temporary config selected the isolated local database emulator.

## Requirement acceptance

| Requirement | Status | Evidence |
|---|---|---|
| VEH-001 | **PASS** | Room CRUD, duplicate nicknames, transactional initial reading and rollback, UID isolation, signed-out denial, restart and offline workflow, and disposable account deletion with B preserved. No application vehicle-count limit. |
| VEH-002 | **PASS** | Both profile types created and viewed on the device; unit tests check every type/fuel combination and repository tests reject an unsupported combination without writing rows. |
| VEH-003 | **PASS** | Optional fields round-trip; maximum lengths, year, capacity and odometer precision survive Room persistence. Unit tests check ranges, dates, applicability and invalid inputs. Vehicle UI suppresses electric engine/tank fields and supports car transmission. |
| VEH-004 | **PASS** | Registration and insurance fields round-trip and can be cleared independently; unit tests cover length, date order, partial and expired values. No legal verification is shown. Source and isolated log review found no sensitive identifier output. |

### Catalogue traceability

The counts above are executed test methods and emulator assertions. The catalogue's TST rows are manual scenario specifications, not additional executable tests. The eight M1 catalogue procedures below retain `NOT RUN` as standalone procedures; the evidence below is the component coverage used for the requirement decision. They are not counted as additional passes. Thus the selected executable checks are 72 PASS / 0 FAIL / 0 NOT RUN; the separate catalogue has 0 additional passes and 8 procedures not run end to end.

| Catalogue cases | Evidence used |
|---|---|
| TST-013, TST-190 | Room CRUD, duplicate names, rollback, foreign IDs, signed-out operations and reopen; device offline workflow and account switching. |
| TST-014, TST-191 | Device car and motorcycle creation; validator checks the complete type/fuel matrix; invalid motorcycle/diesel draft is rejected by the repository. Unknown enum tokens cannot be supplied to the typed domain API. |
| TST-015, TST-192 | Validator boundary and applicability tests, maximum-value Room round trip, UI field visibility and error rendering. UI feedback was checked with representative errors, not every invalid value individually. |
| TST-016, TST-193 | Complete registration/insurance round trip and partial edit, date/length validation, source review and isolated process log check. No vehicle analytics or notification payload is produced in M1. |

## Defects and retests

- Direct account switching could leave the previous garage visible until the new Room query emitted. The repository now emits a loading state on each UID change and the view model clears private state. The direct-switch Room test and UI lifecycle checks passed.
- Credential clearing could suspend after Firebase identity deletion but before the deletion coordinator recorded confirmation. Credential clearing now follows successful coordinator cleanup. The initial lifecycle run exposed the timing boundary; the final disposable-account deletion and the 10 recovery unit tests passed.
- Existing UI test harnesses launched the activity twice or asserted asynchronous theme/scroll state too early. The harnesses now use the appropriate Compose rule, wait for persisted state and establish the signed-out fixture. Earlier navigation and demo harness attempts failed due to fixture state or notification-shade focus; the corrected reruns passed. No acceptance rule was relaxed.

## Limits and follow-up

The physical run used local emulated identities, not live Firebase accounts. Hosted Google sign-in, FCM delivery and live Supabase profile storage were not rerun; historical Phase 04 evidence remains in the progress record. No document, reminder, fuel, service, expense or statistics feature was tested or implemented for M1. Detailed catalogue cases combine evidence across unit, Room, UI and demo runs; a case without its complete specified procedure remains unmarked in the catalogue. Device notification permission and cloud configuration changes were not needed.

The isolated app and test packages, ADB reverse mapping and local emulator were removed or stopped after verification. The original device settings were restored. The temporary demo harness and checkout were removed; the durable Room, validator and Compose tests remain in the repository.

## Files changed during verification

- Application: `VehicleModels.kt`, `RoomVehicleRepository.kt`, `VehicleViewModel.kt` (clear state during UID changes); `FirebaseAuthRepository.kt`, `AccountViewModel.kt` (record deletion confirmation before credential cleanup); `AccountScreen.kt` (describe vehicle deletion).
- Tests: `RoomVehicleRepositoryTest.kt`, `UserAccountMigrationTest.kt`, `VehicleScreensTest.kt`, `DriveVerseNavigationTest.kt`, `NotificationPreferencesAccordionTest.kt`, `VehicleInputValidatorTest.kt`.
- Documentation: this report, `PROGRESS.md`, `ROADMAP.md`, `FEATURES.md`, `USER_STORIES.md`, `BRD.md`, `PHASE_05_VEHICLE_MANAGEMENT.md`, `SRS.md`, `ANDROID_ARCHITECTURE.md`, `CLOUD_CONFIGURATION.md`, `TEST_STRATEGY.md`, `TEST_CASES.md`, `REQUIREMENTS_TRACEABILITY_MATRIX.md`, both README files, `AGENTS.md` and `CHANGELOG.md`.

The workspace already contained the M0/M1 implementation changes when verification began. This list describes the verification changes, not all files changed since the repository's last commit.
