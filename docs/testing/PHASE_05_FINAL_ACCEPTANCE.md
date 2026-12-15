# Phase 05 final acceptance

## Decision

**GO. Phase 05 is COMPLETE** on 2026-12-15. VEH-001 through VEH-014 remain verified. The previously outstanding integrated authenticated ownership and deletion-recovery workflow passed on the Samsung SM-S918B using the local Firebase Auth Emulator. Room remains at version 5.

## Requirement acceptance

| Requirement | Status | Verification | Scope |
|---|---|---|---|
| VEH-001 | PASS | [M1](PHASE_05_M1_VERIFICATION.md) | Vehicle CRUD and owner isolation |
| VEH-002 | PASS | [M1](PHASE_05_M1_VERIFICATION.md) | Car and motorcycle validation |
| VEH-003 | PASS | [M1](PHASE_05_M1_VERIFICATION.md) | Profile field validation |
| VEH-004 | PASS | [M1](PHASE_05_M1_VERIFICATION.md) | Registration and insurance |
| VEH-005 | PASS | [M2](PHASE_05_M2_VERIFICATION.md) | Private documents and active-copy interruption |
| VEH-006 | PASS | [M2](PHASE_05_M2_VERIFICATION.md) | Fuel CRUD and validation |
| VEH-007 | PASS | [M2](PHASE_05_M2_VERIFICATION.md) | Full-to-full mileage |
| VEH-008 | PASS | [M2](PHASE_05_M2_VERIFICATION.md) | Canonical odometer history |
| VEH-009 | PASS | [M3](PHASE_05_M3_VERIFICATION.md) | Service records |
| VEH-010 | PASS | [M3](PHASE_05_M3_VERIFICATION.md) | Independent reminders |
| VEH-011 | PASS | [M3](PHASE_05_M3_VERIFICATION.md) | Insurance expiry |
| VEH-012 | PASS | [M3](PHASE_05_M3_VERIFICATION.md) | Optional PUC |
| VEH-013 | PASS | [M3](PHASE_05_M3_VERIFICATION.md) | Linked and standalone expenses |
| VEH-014 | PASS | [M4](PHASE_05_M4_VERIFICATION.md) | Derived statistics and current record history |

## Fresh closure execution

| Suite | PASS | FAIL | NOT RUN |
|---|---:|---:|---:|
| Android JVM tests | 66 | 0 | 0 |
| Focused device regression | 31 | 0 | 0 |
| Integrated device workflow phases | 5 | 0 | 0 |
| Firebase Auth and RTDB emulator tests | 7 | 0 | 0 |
| Total executed in these suites | 109 | 0 | 0 |

Ten hosted procedures remain **NOT APPLICABLE** with owner approval and individual justifications in [M4](PHASE_05_M4_VERIFICATION.md). They are excluded from PASS counts. The five integrated phases form one workflow. Historical M1–M4 runs overlap and are not added to the fresh count.

The focused device suite covered UserAccountMigrationTest, RoomVehicleRepositoryTest, VehicleM2RepositoryTest, VehicleMaintenanceRepositoryTest, VehicleHistoryRepositoryTest and VehicleNotificationRegressionTest. It exercised populated migration and foreign-key checks, ownership, document cleanup, maintenance and notification cancellation. The JVM suite includes authentication mapping and account-deletion recovery tests. The emulator suite covered Auth lifecycle and default-deny RTDB rules. Expected permission-denied messages came from negative security tests.

## Integrated device evidence

The isolated application ID was com.driveverse.app.m4verify. ADB reported an authorized USB Samsung SM-S918B. The debug test build used the demo-driveverse Auth and RTDB emulators through ADB reverse ports 9099 and 9000. No hosted project or live account was used. The test called the production FirebaseAuthRepository, Room repositories, document vault, notification coordinator and AccountDeletionCoordinator. Firebase returned the actual emulator UIDs. Credentials were generated at runtime and kept in the isolated package's private preferences until cleanup.

| Phase | Result | Evidence |
|---|---|---|
| Registration and verification | PASS | Two distinct email accounts registered through the production repository, emulator email verification was applied, and reloaded users reported verified email. |
| Ownership and switching | PASS | A created linked profile, registration, insurance, PUC, private document, readings, fuel, service, expenses and reminders. Sign-out cleared access and cancelled the scheduled job and visible notification while preserving files. B could not read or modify A records or render A documents. B created its own data. Signing back into A restored the original UID, data, statistics and eligible scheduling. |
| Offline session | PASS | With no active default network, a restarted process restored A's Firebase session, read the private document and statistics, and created and deleted a reading. Connectivity was restored afterward. |
| Interrupted deletion | PASS | A reauthenticated and deleted its emulator identity through the production coordinator. A controlled failure after the durable confirmation left the local cleanup job and data recoverable. |
| Restart and preservation | PASS | A new process launched MainActivity and its account ViewModel recovered the pending cleanup. Repeated recovery was safe. All A-owned rows and private files were removed, A could no longer sign in, and B signed in with its records and documents intact. A reminder delivery attempt produced no stale notification or deleted-owner job. B was then deleted as disposable test cleanup. |

The integrated tests exercise the production authentication repository directly. They do not automate typing into the sign-in UI. Device-token registration is not applicable in the emulator build, so live FCM registration and delivery are not evidenced by this run. The separate emulator rules tests cover synthetic registration lifecycle and owner isolation.

## Prior evidence and resolved failures

The previous final decision was NO-GO because the earlier ownership workflow used a synthetic authentication adapter. That limitation is resolved by the integrated run above. [M1](PHASE_05_M1_VERIFICATION.md), [M2](PHASE_05_M2_VERIFICATION.md), [M3](PHASE_05_M3_VERIFICATION.md) and [M4](PHASE_05_M4_VERIFICATION.md) retain their historical execution evidence.

The nine catalogue procedures and the direct active document-stream interruption passed in the M4 run. The interruption stopped the isolated process after a partial file reached at least 32 KiB. Restart verification confirmed cleanup, preservation of other files and a subsequent successful import. M4 retained four first-run device failures and their successful targeted reruns. The earlier composite execution had 131 PASS and 4 FAIL before correction.

During closure, the initial JUnit discovery attempts failed because a test method returned a Boolean. The method was corrected to return Unit. An isolated JVM build also used an outdated copied fixture and failed compilation. Refreshing the fixture from the workspace resolved that build failure. These setup failures are excluded from the executed-test PASS count.

## Limits and cleanup

No production security rules, Room schema or cloud resources changed. Local notifications remain best effort and subject to Android permission, channel and scheduling behavior. Hosted FCM and private-storage procedures remain excluded under the owner's Phase 05 decision and retained for future applicable work.

The earlier M4 lint run reported 0 errors and 10 warnings. Closure changed only test code and documentation, so lint was not rerun. The findings were OldTargetApi, CredentialManagerMisuse, DiscouragedApi, ObsoleteSdkInt and six UseKtx findings. The Credential Manager findings warrant a separate authentication API review. The other findings concern platform compatibility or API usage.

The isolated application and test packages were uninstalled, ADB reverse mappings removed, and Wi-Fi, mobile data and airplane mode restored to their original settings. Only disposable emulator identities and synthetic files were used. No real account was deleted.

## Reproduction notes

The test is in android/app/src/androidTest/java/com/driveverse/app/IntegratedVehicleAcceptanceTest.kt. It deliberately requires the isolated com.driveverse.app.m4verify package, a demo-driveverse emulator configuration, loopback emulator hosts and no Supabase or Crashlytics configuration. Use a disposable build copy with synthetic Google services configuration and debug-only cleartext access for the loopback emulator. Never use a hosted project for this test.

Start the Auth and Database emulators with the repository firebase.json and the demo-driveverse project ID. Reverse USB ports 9099 and 9000 to the host, install the isolated debug and test APKs, and grant notification permission to the isolated package. Run the five methods in the order listed in [test cases](TEST_CASES.md), force-stopping the isolated app between methods. Disable connectivity only for the offline method and restore the original settings before deletion. The local runner removed its packages and reverse mappings in a cleanup block.

## Phase 06 readiness

The Phase 05 dependency is satisfied. Phase 06, Trip planning and maps, also requires the provider, key and privacy controls in the [roadmap](../development/ROADMAP.md) to be verified at entry. Separate owner authorization is required. Phase 06 remains NOT STARTED.
