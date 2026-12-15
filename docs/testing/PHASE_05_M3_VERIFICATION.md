# Phase 05 M3 runtime verification — 2026-12-15

## Closure assessment

**M3 GO** for VEH-009–VEH-013. Phase 05 remains **IN PROGRESS**. VEH-014 and M4 remain **NOT STARTED and unauthorized**. M4 can be reviewed by the owner; implementation requires explicit authorization. [M1](PHASE_05_M1_VERIFICATION.md) and [M2](PHASE_05_M2_VERIFICATION.md) retain their historical evidence.

| Requirement | Status | Evidence |
|---|---|---|
| VEH-009 | PASS | Service CRUD on car and motorcycle, applicable categories, historical validation, canonical odometer relationships and preservation of linked expenses. |
| VEH-010 | PASS | Independent oil, tyre and brake schedules, date and odometer thresholds, revision invalidation, deduplication, cancellation and actual local delivery. |
| VEH-011 | PASS | Insurance expiry creation, change and removal, due states and actual generic notification delivery. |
| VEH-012 | PASS | Optional PUC data and date validation, expiry changes/removal, due states and actual generic notification delivery. |
| VEH-013 | PASS | Standalone and linked expense CRUD, one authoritative amount, edits in either direction, unlink/preservation, retry uniqueness and separate currency totals. |

## Environment and isolation

The connected Samsung SM-S918B ran Android API 36. ADB 37 reported the device authorized and responsive over USB. The ADB server used its default port 5037. The isolated application and instrumentation IDs were `com.driveverse.app.m3verify` and `com.driveverse.app.m3verify.test`. The installed `com.driveverse.app.test` and production application data were left untouched.

Builds used a temporary copy of the Android sources with only the test application ID and synthetic Firebase configuration changed. The local Auth and RTDB emulators used `demo-driveverse`, ports 9099 and 9000, and USB reverse mappings to the device loopback. No hosted resources, billing settings or real accounts were accessed. Synthetic accounts and records were used throughout. Temporary test-only harnesses exercised production repositories, notification code and UI. They were removed after verification.

## Automated results

| Final execution | PASS | FAIL | NOT RUN |
|---|---:|---:|---:|
| Android JVM tests | 55 | 0 | 0 |
| Firebase Auth/RTDB emulator assertions | 6 | 0 | 0 |
| Selected Android instrumentation | 44 | 0 | 0 |
| Supplemental device acceptance methods | 8 | 0 | 0 |
| **Final scoped automated total** | **113** | **0** | **0** |

The eight supplemental methods cover denied permission and fallback, service/expense and independent schedules, production job delivery and account isolation, vehicle/account deletion cleanup, physical service/expense screens, the Android permission prompt, offline CRUD, and persistence after restart. Fixture setup and cleanup methods are excluded. Manual notification tap and lifecycle checks are described separately. The final counts describe the successful reruns, and earlier failures are recorded below.

Selected instrumentation passed for `VehicleMaintenanceRepositoryTest` (11), `VehicleM2RepositoryTest` (6), `VehicleM2ScreensTest` (3), `UserAccountMigrationTest` (3), `RoomVehicleRepositoryTest` (7), `VehicleScreensTest` (7), `DriveVerseNavigationTest` (1), `NotificationPreferencesAccordionTest` (2), `NotificationPreferencesPersistenceTest` (1) and `GoogleClientIdFallbackTest` (3). This includes populated v4→v5 migration, the supported historical chain, account/vehicle/document/fuel/reading preservation, transaction rollback, owner isolation and earlier-phase regressions.

Debug APK and instrumentation APK assembly passed. Android lint passed with 0 errors and 10 warnings. The warnings remain in the build output and should be reviewed with future maintenance. Compilation and packaging are reported separately from executed tests.

### Commands and configuration

From the isolated `android` directory, the following Gradle tasks were run with Android Studio JBR, the local Android SDK and `GRADLE_USER_HOME=C:\DriveVerse\android\.gradle-home`. The build used offline dependencies, one worker and no build cache.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME = 'C:\DriveVerse\android\.gradle-home'
$gradle = 'C:\DriveVerse\android\.gradle-home\wrapper\dists\gradle-9.4.1-bin\arn2x92ynaizyzdaamcbpbhtj\gradle-9.4.1\bin\gradle.bat'
$flags = @('--offline','--no-build-cache','--no-daemon','--max-workers=1',
  '-Pfirebase.useEmulators=true','-Pfirebase.useLive=false',
  '-Pfirebase.emulatorProjectId=demo-driveverse',
  '-Pfirebase.authEmulatorHost=127.0.0.1','-Pfirebase.databaseEmulatorHost=127.0.0.1')
& $gradle :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug @flags
```

The local Firebase CLI ran `firebase emulators:start --project demo-driveverse --only auth,database --config .m3runtime/firebase.json`. The assertion command was `npm --prefix firebase run test:emulator:unit` while the emulators were running. The debug and test APKs were installed with `adb -s $serial install -r` using the isolated APK paths. USB mappings used `adb -s $serial reverse tcp:9099 tcp:9099` and the equivalent command for 9000.

The selected device execution used the following class filter. The instrumentation runner returned `OK (44 tests)` and `INSTRUMENTATION_CODE: -1`.

```powershell
$serial = '<authorized USB device serial>'
$classes = @('VehicleMaintenanceRepositoryTest','VehicleM2RepositoryTest','VehicleM2ScreensTest',
  'UserAccountMigrationTest','RoomVehicleRepositoryTest','VehicleScreensTest','DriveVerseNavigationTest',
  'NotificationPreferencesAccordionTest','NotificationPreferencesPersistenceTest','GoogleClientIdFallbackTest')
$filter = ($classes | ForEach-Object { "com.driveverse.app.$_" }) -join ','
adb -s $serial shell am instrument -w -r -e class $filter com.driveverse.app.m3verify.test/androidx.test.runner.AndroidJUnitRunner
```

Supplemental methods ran individually with the same runner and `-e class com.driveverse.app.M3RuntimeVerificationTest#METHOD` or `com.driveverse.app.M3PhysicalScreensTest#METHOD`. Methods were `permissionDeniedAndPreferenceFallback`, `serviceExpenseAndIndependentSchedules`, `productionJobDeliveryAndAccountIsolation`, `vehicleAndAccountDeletionCancelNotifications`, `exerciseOfflineFixture`, `verifyOfflinePersistenceAndPrepareLifecycle`, `serviceAndExpenseScreensForCarAndMotorcycle` and `notificationPermissionPrompt`. Setup and cleanup used `prepareOfflineFixture`, `cleanupOfflineFixture`, `prepareNotificationTapFixture` and `cleanupNotificationTapFixture`.

## Physical and lifecycle evidence

- Real Compose screens on the Samsung passed service create/view/edit/delete and linked/standalone expense operations for car and motorcycle. Repository checks also verified cost edits in both directions, linked expense deletion, standalone preservation, distinct currencies and duplicate submissions.
- Scheduling reconciliation created the expected jobs. A controlled `adb shell cmd jobscheduler run -f com.driveverse.app.m3verify 50705` executed the production JobService. Android notification records confirmed four generic notifications for service date, service odometer, insurance and PUC. A repeated job produced no duplicate delivery. Revisions, cancellation and preference changes invalidated obsolete work. This is actual OS delivery evidence under controlled execution, with no exact delivery-time guarantee.
- Permission denial preserved in-app states. The real Android permission prompt was exercised and allowed on the isolated app. Disabling the maintenance preference suppressed delivery. A manual tap on an actual individual system notification opened the owner-checked Maintenance reminders screen. No production notification was tapped.
- Background process termination removed the process while the pending job remained. Normal restart restored the app. Explicit force-stop removed the job; launch rebuilt it. Changing the device time zone from Asia/Kolkata to Europe/London changed the scheduled target and restoring the zone restored the target. A user-approved reboot completed and the persisted job was waiting afterward. Android may delay or suppress jobs under battery restrictions, force-stop or permission changes.
- With Wi-Fi and mobile data temporarily disabled and the test reverse mappings removed, local service/expense CRUD, reminder states and persistence across separate instrumentation processes passed. Local notification behavior was checked offline through the production coordinator; actual JobService delivery was independently verified online. Connectivity was restored and local data remained consistent. No vehicle synchronization is implemented.
- Two disposable accounts verified owner-scoped records, cleared state on switching, rejection of stale work, notification dismissal on sign-out and restoration of eligible schedules on sign-in. Vehicle and disposable-account deletion removed dependent records, pending jobs and visible notifications while preserving the other account. Existing account deletion recovery tests passed.
- The isolated packages, synthetic fixtures and USB reverse mappings were removed. Wi-Fi, mobile data, automatic time zone and Asia/Kolkata were restored and checked. The temporary local emulators were stopped.

## Defects and limits

The first selected run had 38 PASS and 6 FAIL. Five migration failures exposed an Android SQLite foreign-key rename issue in the v4→v5 migration. The migration now backs up fuel rows, renames the odometer table, recreates fuel with the final foreign-key target and restores the rows. The remaining failure was a stale UI deletion-confirmation assertion, updated to match the expanded M3 confirmation. The existing populated migration and UI regression tests then passed in the full 44-test rerun. JVM, emulator, build and lint checks were rerun successfully.

Temporary harness attempts also encountered an ambiguous Compose match, a sleeping screen, a background activity launch restriction and a collapsed notification group. Harness selection and screen handling were corrected. System notification navigation was ultimately verified by an actual tap. The blocked programmatic tap attempts are not counted as passing tests.

The historical M2 exclusions remain open: 10 hosted-configuration procedures, 9 standalone catalogue procedures and direct interruption of an active file stream. M2 simulated orphan recovery passed historically. These exclusions are outside the M3 test counts and remain for M4 review. Component and device evidence here does not establish execution of every standalone catalogue procedure. No live deployment, billing change, real-account deletion, commit or push was performed.

### Earlier implementation checkpoint

Before device execution, 55 JVM tests and 6 emulator assertions passed, while 44 selected instrumentation tests were NOT RUN and closure was NO-GO. A separate SQLite 3.45.1 check exercised the v4→v5 SQL on populated synthetic data, compared all 15 tables with the exported schema and checked foreign keys and cascades. That host check could not establish Android migration behavior. Initial compilation errors in two named UI arguments and an incorrect expected date in a JVM offset test were corrected during implementation. The Android run subsequently exposed the migration issue described above.

### Files changed during runtime verification

- `android/app/src/main/java/com/driveverse/app/core/database/VehicleMaintenanceMigration.kt` — corrected the Android foreign-key migration.
- `android/app/src/androidTest/java/com/driveverse/app/VehicleScreensTest.kt` — updated the deletion-confirmation assertion.
- This report and the linked progress, roadmap, feature, test, architecture and changelog documentation were synchronized to the observed results.

The cumulative M3 implementation inventory follows.

## Files created and modified

### Created

- `android/app/schemas/com.driveverse.app.core.database.DriveVerseDatabase/5.json`
- `android/app/src/androidTest/java/com/driveverse/app/LegacyDatabaseFixture.kt`
- `android/app/src/androidTest/java/com/driveverse/app/VehicleMaintenanceRepositoryTest.kt`
- `android/app/src/main/java/com/driveverse/app/VehicleMaintenanceViewModel.kt`
- `android/app/src/main/java/com/driveverse/app/core/data/vehicle/CanonicalReadingStore.kt`
- `android/app/src/main/java/com/driveverse/app/core/data/vehicle/MaintenanceScheduleStore.kt`
- `android/app/src/main/java/com/driveverse/app/core/data/vehicle/RoomVehicleMaintenanceRepository.kt`
- `android/app/src/main/java/com/driveverse/app/core/database/VehicleMaintenanceEntities.kt`
- `android/app/src/main/java/com/driveverse/app/core/database/VehicleMaintenanceMigration.kt`
- `android/app/src/main/java/com/driveverse/app/core/domain/vehicle/VehicleMaintenanceModels.kt`
- `android/app/src/main/java/com/driveverse/app/core/integration/notifications/LocalVehicleNotifications.kt`
- `android/app/src/main/java/com/driveverse/app/core/integration/notifications/VehicleReminderCoordinator.kt`
- `android/app/src/main/java/com/driveverse/app/core/integration/notifications/VehicleReminderJobService.kt`
- `android/app/src/main/java/com/driveverse/app/ui/screens/VehicleMaintenanceScreen.kt`
- `android/app/src/test/java/com/driveverse/app/core/domain/vehicle/VehicleMaintenanceRulesTest.kt`
- `docs/testing/PHASE_05_M3_VERIFICATION.md`

### Modified

- `AGENTS.md`
- `CHANGELOG.md`
- `README.md`
- `android/app/build.gradle.kts`
- `android/app/src/androidTest/java/com/driveverse/app/UserAccountMigrationTest.kt`
- `android/app/src/androidTest/java/com/driveverse/app/VehicleM2RepositoryTest.kt`
- `android/app/src/androidTest/java/com/driveverse/app/VehicleScreensTest.kt`
- `android/app/src/main/AndroidManifest.xml`
- `android/app/src/main/java/com/driveverse/app/DriveVerseApplication.kt`
- `android/app/src/main/java/com/driveverse/app/MainActivity.kt`
- `android/app/src/main/java/com/driveverse/app/core/data/account/AccountDeletionCoordinator.kt`
- `android/app/src/main/java/com/driveverse/app/core/data/vehicle/RoomVehicleM2Repository.kt`
- `android/app/src/main/java/com/driveverse/app/core/data/vehicle/RoomVehicleRepository.kt`
- `android/app/src/main/java/com/driveverse/app/core/database/DatabaseModule.kt`
- `android/app/src/main/java/com/driveverse/app/core/database/DriveVerseDatabase.kt`
- `android/app/src/main/java/com/driveverse/app/core/database/VehicleEntities.kt`
- `android/app/src/main/java/com/driveverse/app/core/domain/vehicle/VehicleInputValidator.kt`
- `android/app/src/main/java/com/driveverse/app/core/domain/vehicle/VehicleModels.kt`
- `android/app/src/main/java/com/driveverse/app/core/integration/IntegrationBindings.kt`
- `android/app/src/main/java/com/driveverse/app/ui/navigation/DriveVerseNavigation.kt`
- `android/app/src/main/java/com/driveverse/app/ui/screens/DriveVerseScreens.kt`
- `android/app/src/main/java/com/driveverse/app/ui/screens/VehicleScreens.kt`
- `docs/README.md`
- `docs/business/FEATURES.md`
- `docs/business/USER_STORIES.md`
- `docs/design/NAVIGATION_STRUCTURE.md`
- `docs/design/SCREEN_INVENTORY.md`
- `docs/development/PROGRESS.md`
- `docs/development/ROADMAP.md`
- `docs/security/ACCESS_CONTROL.md`
- `docs/security/DATA_RETENTION.md`
- `docs/security/SECURITY.md`
- `docs/technical/ANDROID_ARCHITECTURE.md`
- `docs/technical/DATABASE_SCHEMA.md`
- `docs/technical/NOTIFICATION_SYSTEM.md`
- `docs/technical/OFFLINE_SYNC.md`
- `docs/technical/PHASE_05_VEHICLE_MANAGEMENT.md`
- `docs/testing/REQUIREMENTS_TRACEABILITY_MATRIX.md`
- `docs/testing/TEST_CASES.md`
- `docs/testing/TEST_STRATEGY.md`
