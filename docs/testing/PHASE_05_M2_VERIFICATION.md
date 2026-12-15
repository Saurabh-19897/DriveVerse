# Phase 05 M2 verification — 2026-12-15

## Scope and decision

M2 covers VEH-005–VEH-008. Phase 05 remains IN PROGRESS. VEH-009–VEH-014 and milestones M3–M4 remain unauthorized. [M1 evidence](PHASE_05_M1_VERIFICATION.md) and Phase 04 evidence are preserved.

**M2 GO** on 2026-12-15 for VEH-005–VEH-008. The owner must separately authorize M3 before implementation begins.

## Implementation and data lifecycle

The Vehicle Details screen links to the document vault, fuel logs and mileage, and odometer history. The screens support local CRUD, confirmation before deletion, validation feedback, empty states and in-app document preview.

Room v4 adds `vehicle_documents`, `fuel_logs` and `vehicle_deletion_jobs`. The non-destructive 3→4 migration preserves existing profiles, vehicles and INITIAL readings. The 1→2→3 migrations remain registered. A unique owner/vehicle/time index identifies canonical readings. A fuel log references the owner, vehicle and reading through an immediate composite foreign key. Fuel edits unlink and relink the reading in one transaction. Current odometer and mileage are derived from source rows. The v4 Room identity hash is `dace6390c757de9d653aebdd8f709302`.

The system picker grants temporary access to the selected document. The app streams it into private temporary storage, validates MIME, signature, readability and the 10,000,000-byte limit, then moves it to an opaque owner-scoped path and records metadata. The app reconciles orphaned files and pending document deletions on access. Vehicle deletion records a retryable job before removing files and rows. Confirmed account deletion removes only the target owner's files and local rows through the existing recovery workflow. No vehicle cloud path, backup, broad storage permission or custom encryption was added.

## Execution evidence

| Gate | Result |
|---|---|
| Android JVM | 46/46 passed, 0 failures or skips. Includes six M2 rule tests and the existing account-deletion recovery suite. |
| Android build and lint | `:app:assembleDebug`, `:app:assembleDebugAndroidTest` and `:app:lintDebug` succeeded. Lint reported 0 errors and 9 warnings. Two are M2 KTX suggestions, and seven are existing warnings. |
| Samsung SM-S918B | 33 selected instrumentation tests passed. `VehicleM2RepositoryTest` 6, `VehicleM2ScreensTest` 3, `UserAccountMigrationTest` 3, `RoomVehicleRepositoryTest` 7, `VehicleScreensTest` 7, navigation 1, notification accordion 2, notification persistence 1 and Google fallback 3. |
| Physical picker and offline UI | 2/2 temporary harness tests passed. The actual Android picker was cancelled, reopened and used to import a synthetic PNG. The preview and confirmed deletion passed. Fuel and odometer create, edit and delete passed with Internet permission absent from the isolated app. |
| Physical process restart | 2/2 temporary harness steps passed. After force-stopping the isolated app, the next process opened the saved database, rendered the document and checked fuel and odometer data. A second synthetic owner could not read the vehicle or file. |
| Physical disposable account lifecycle | 1/1 temporary harness test passed using two disposable Firebase Auth emulator identities. A signed out, B could not access A, A returned and was deleted through the production coordinator, and B's rows and file remained. B was then deleted. Cloud photo and device-token collaborators were no-ops because the test created neither. |
| Firebase emulator security | 6/6 passed against local Auth and RTDB emulators. No hosted resources were changed. |

The Samsung runs used a separate application ID and synthetic data. The picker and restart harnesses and the local Auth emulator configuration were temporary and are not part of the production app. The device's network settings were unchanged. The local Auth test used a temporary ADB reverse mapping to loopback port 19099, which was removed afterward.

### Requirement evidence

| Requirement | Status | Evidence |
|---|---|---|
| VEH-005 | **PASS** | Device Room tests imported PDF, JPEG and PNG, rejected unsupported, mismatched, truncated and oversized content, accepted the exact size boundary, checked path traversal, missing files, owner isolation and deletion. An orphan temporary file and a pending deletion were recovered. The system picker, preview and deletion passed on the device. |
| VEH-006 | **PASS** | Room and JVM tests cover exact quantities and currency precision, compatibility, duplicate times, EV rejection, historical edits and deletion, rollback and account isolation. Offline UI CRUD and persistence passed. |
| VEH-007 | **PASS** | The 10,000 km full, 10 L partial and 10,600 km / 20 L full example yields 600/30 = 20.0 km/L. Tests cover CNG km/kg, multiple intervals, weighted average and best values, invalid or missing readings, incompatible types/units and recomputation after edits/deletes. |
| VEH-008 | **PASS** | The immediate migration preserves INITIAL data. Historical and linked readings, same-event reuse, monotonic neighbor validation, deletion restrictions and current-value recalculation passed. The historical migration chain and owner foreign keys passed on the device. |

### Counts and exclusions

Final selected executable checks total **90 PASS / 0 FAIL / 0 NOT RUN**. This is 46 JVM tests, 33 durable device tests, 5 temporary device checks and 6 emulator assertions. The two restart steps are counted separately. The build and lint gates are reported separately.

Ten live-configuration instrumentation methods were **NOT RUN**. They require hosted Firebase/FCM or hosted storage and fall outside this local-only authorization. Eight catalogue procedures, TST-017–020 and TST-194–197, and the supplemental P05-DOC-001 procedure remain **NOT RUN** as standalone end-to-end procedures. Their component checks are mapped above and are not counted again as additional passes. The separate exclusions therefore total 19 NOT RUN entries.

The device test runner's result was checked for its OK count. Earlier failed attempts are described below and are excluded from the final distinct-check totals. Compilation alone is not counted as execution.

### Commands and environment

The workspace used Android Studio JBR 21 and Gradle 9.4.1 with the installed offline dependency cache. The final gates ran `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` with `--offline --no-build-cache --no-daemon --max-workers=1`. The device runner used `adb shell am instrument -w -e class <class-list> <isolated-test-package>/androidx.test.runner.AndroidJUnitRunner`. The local RTDB rules suite ran with the Firebase emulator and `npm --prefix firebase run test:rules:unit`. The Auth emulator assertions ran locally.

## Defects and recovery

- The first test document fixture could not write into the test APK's private cache from the target process. A test-only Java content provider now owns its fixture files. The corrected repository suite passed.
- The isolated Google fallback test needed a synthetic Firebase default app and a test-only Crashlytics build-ID override. No production Firebase configuration changed.
- UI harness attempts encountered duplicate dialog labels and a sleeping device. Corrected dialog selection and an awake screen produced passing runs.
- A new rollback check exposed problematic deferred foreign-key handling on the device. The canonical reading foreign key is now immediate. Fuel edits unlink and relink within the transaction, and the rollback check verifies that invalid writes leave no rows.

## Limits and follow-up

Document recovery was verified by creating an orphan temporary file and a pending deletion. A process was not killed mid-stream during a large import. The app's reconciliation path handles abandoned files on the next owner access. The physical restart check used a saved document and a force-stop. Tests ran on one Samsung device, so other Android versions and document providers remain platform coverage limits.

No mandatory manual action or cloud setup remains. An optional check can exercise another Android document provider.

1. Sign in with a disposable test account and open Vehicle Details → Documents → Import document.
2. Choose a category and select a synthetic PDF, JPEG or PNG of at most 10,000,000 bytes. The document should appear in the list.
3. Restart the app and open the document. The in-app preview should render it.
4. Choose Delete and confirm. The list should no longer contain the document. Record the device and provider if this additional check is performed.

**M3 readiness** is GO for owner review after M2 closure. M3 implementation requires separate owner authorization. M3 and M4 were not implemented. No live deployment, billing change, commit or push was performed.

## Files

New application files under `android/app/src/main/java/com/driveverse/app` include `VehicleM2ViewModel.kt`, `core/database/VehicleM2Entities.kt`, `core/domain/vehicle/VehicleM2Models.kt`, `core/domain/vehicle/VehicleM2Repository.kt`, `core/data/vehicle/RoomVehicleM2Repository.kt`, `core/data/vehicle/VehicleDocumentFiles.kt` and `ui/screens/VehicleM2Screen.kt`.

Modified application files include `MainActivity.kt`, `VehicleViewModel.kt`, `core/data/account/AccountDeletionCoordinator.kt`, `core/data/vehicle/RoomVehicleRepository.kt`, `core/database/DatabaseModule.kt`, `DriveVerseDatabase.kt`, `VehicleEntities.kt`, `core/integration/IntegrationBindings.kt`, `ui/navigation/DriveVerseNavigation.kt` and `ui/screens/VehicleScreens.kt`.

New tests include `VehicleM2RulesTest.kt`, `VehicleM2RepositoryTest.kt`, `VehicleM2ScreensTest.kt`, `SyntheticVehicleDocumentProvider.java` and the androidTest manifest. Existing `RoomVehicleRepositoryTest.kt`, `UserAccountMigrationTest.kt` and `AccountDeletionCoordinatorTest.kt` were updated. The Room v4 schema export and this report are new.

Documentation changes are in `AGENTS.md`, `README.md`, `CHANGELOG.md`, `docs/README.md`, `docs/business/FEATURES.md`, `docs/business/USER_STORIES.md`, `docs/development/ROADMAP.md`, `docs/development/PROGRESS.md`, `docs/design/NAVIGATION_STRUCTURE.md`, `docs/design/SCREEN_INVENTORY.md`, `docs/security/DATA_RETENTION.md`, `docs/security/SECURITY.md`, `docs/technical/ANDROID_ARCHITECTURE.md`, `docs/technical/DATABASE_SCHEMA.md`, `docs/technical/PHASE_05_VEHICLE_MANAGEMENT.md`, `docs/testing/REQUIREMENTS_TRACEABILITY_MATRIX.md`, `docs/testing/TEST_CASES.md` and `docs/testing/TEST_STRATEGY.md`.
