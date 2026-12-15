# Test Strategy

Phase 05 closure passed on 2026-12-15. The integrated Samsung Auth Emulator workflow passed all five phases. See [final acceptance](PHASE_05_FINAL_ACCEPTANCE.md) for fresh regression counts and historical limits.

Phase 05 final verification is recorded in [M4 verification](PHASE_05_M4_VERIFICATION.md) and [final acceptance](PHASE_05_FINAL_ACCEPTANCE.md). Execution counts exclude historical overlap and NOT APPLICABLE procedures.

## Phase 05 closure verification

The production Firebase authentication repository ran against the local demo Auth Emulator on the isolated Samsung package. Five instrumentation phases covered registration, switching, offline persistence, interrupted deletion and application-startup recovery. Fresh JVM, focused device and emulator regression results are recorded in the [final acceptance report](PHASE_05_FINAL_ACCEPTANCE.md). Hosted procedures remain individually NOT APPLICABLE as approved.

## Phase 05 M2 verification

M2 covers VEH-005–VEH-008. JVM tests exercise exact numeric validation, full-to-full intervals, compatible averages and best values, and chronological checks. Room instrumentation exercises actual migration, owner-scoped CRUD, canonical reading links, transaction rollback, document validation, file reconciliation and disposable account cleanup. Compose tests cover category and deletion confirmation, fuel forms and linked odometer restrictions. The Samsung checks include the system picker, offline CRUD, process restart and local Auth emulator account deletion. M2 passed. Execution results and limits are recorded in [M2 verification](PHASE_05_M2_VERIFICATION.md). Phase 05 remains IN PROGRESS.

## Phase 05 M1 closure — 2026-12-15

**GO** for VEH-001–VEH-004. Final selected checks: 39/39 JVM, 27/27 device instrumentation and 6/6 Firebase Emulator assertions; debug build and lint passed (0 errors, 7 warnings). Offline and disposable-account lifecycle checks passed. See [M1 verification](PHASE_05_M1_VERIFICATION.md) for commands, evidence and limitations. Phase 05 remains IN PROGRESS. M2 VEH-005–VEH-008 is authorized; M3–M4 remain unauthorized.

No suite was run in Phase 01.

## Phase 05 M1 verification plan (approved)

M1 is authorized only for VEH-001–VEH-004. Run vehicle validator/model boundary tests as local unit tests; Room DAO, transactional CRUD, FK, populated v2→v3 migration and account cleanup as Room/instrumentation tests; repository Auth A/B/sign-out/signed-out isolation with fake sessions; Compose screen/navigation tests on an available emulator/device; build/lint and relevant Phase 02–04 regressions. Offline CRUD is a local Room test plus device airplane-mode/restart check where available. All detailed case definitions are in [TEST_CASES.md](TEST_CASES.md) and supplemental P05-MIG/LIFE/DELETE/UI/REG cases. Use only synthetic UIDs and test databases; never target a live user's data. No Firebase/Supabase deployment is part of M1. A test without an available device/emulator remains NOT RUN and is excluded from PASS counts.

## Earlier Phase 05 M1 execution checkpoint — 2026-12-15 (historical)

M1 implementation is in progress. This checkpoint records actual local verification; it does not close an acceptance case or mark a VEH requirement passed.

| Gate | Command / environment | Result |
|---|---|---|
| Android JVM suite | Gradle 9.4.1, Android Studio JBR Java 21, offline; `:app:testDebugUnitTest` | **PASS — 38 tests, 0 failures, 0 errors, 0 skipped.** Includes 6 vehicle validator tests and the existing 10 account-deletion recovery tests plus auth, navigation-destination, formatter and notification-payload unit coverage. |
| Android test-source compilation | `:app:compileDebugAndroidTestKotlin` | **PASS — source compilation only.** `UserAccountMigrationTest`, `RoomVehicleRepositoryTest` and the new `VehicleScreensTest` compile alongside existing Compose/navigation instrumentation; no instrumentation was executed. |
| Debug package | `:app:assembleDebug` | **PASS — BUILD SUCCESSFUL.** The generated debug APK is local build output and was not installed on a device. |
| Android lint | `:app:lintDebug` | **PASS — task successful, 0 errors and 7 warnings.** Warnings are in existing target SDK, Credential Manager, resource lookup, SDK guard and SharedPreferences KTX call sites; the M1 Home composable modifier warning was corrected, and no vehicle-domain, Room-entity or vehicle-screen lint finding was reported. |
| Firebase Auth/RTDB Emulator regression | `npm --prefix firebase test` (run 2026-12-14); local `demo-driveverse` emulators | **6/6 Node assertions passed**, including cross-UID and locked future-business-path rules. The overall Firebase CLI command exited 1 after the test script succeeded because its cached config/update-check cleanup reported unavailable network and invalid local CLI credentials. This is recorded as a runner failure, not an assertion failure. No live Firebase project was contacted or changed. |
| Connected Room/Compose instrumentation and physical offline CRUD | `adb devices -l`; no connected Gradle test was started | **NOT RUN.** Eight M1-specific instrumentation methods (3 migration/schema, 1 repository isolation, 4 UI) and existing connected navigation tests were not executed. The ADB device query did not return within 10 seconds and was interrupted; the Android Emulator executable and local AVDs are absent. Android-test compilation is not execution evidence. No device was installed, cleared or otherwise changed. |
| Requirement acceptance cases | TST-013–TST-016, TST-190–TST-193, P05-MIG-001, P05-LIFE-001, P05-DELETE-001, P05-UI-001, P05-REG-001 | **NOT RUN as complete acceptance cases.** The unit suite gives partial validator evidence only. Room migration/cascade, transactional repository CRUD, account switching, UI, and device offline/restart scenarios still need instrumentation or an available test target. |

**Current counts:** 38 Android unit tests passed; 6 Firebase Emulator assertions passed; 0 test/assertion failures. The Firebase CLI wrapper exited 1 after those assertions. Eight M1-specific instrumentation methods and manual device scenarios were not run. No Phase 05 requirement is PASS; VEH-001–VEH-004 remain IN PROGRESS, and VEH-005–VEH-014 remain NOT STARTED.

### Earlier manual prerequisite to close M1 (historical)

No Firebase Console, Supabase, billing, or cloud configuration change is required. This workspace has no Android Emulator executable or local AVD, and ADB did not return a device list. The remaining automated Room/Compose and device checks require an authorized Android target:

1. In Android Studio **SDK Manager → SDK Tools**, install **Android Emulator** and one compatible emulator system image (API 36 is suitable for this project). In **Device Manager**, create and start a disposable AVD. Alternatively, connect a designated test device with USB debugging enabled; do not use a device containing production DriveVerse data or a non-test account session.
2. In PowerShell run `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices -l`. Expected: the command returns promptly and lists the emulator or selected test device with state `device` (not `offline` or `unauthorized`).
3. From `C:\DriveVerse\android`, run `.\gradlew.bat :app:connectedDebugAndroidTest`. Expected: Gradle completes with `BUILD SUCCESSFUL`; review the HTML report at `app\build\reports\androidTests\connected\debug\index.html` and XML results under `app\build\outputs\androidTest-results\connected\debug\`.
4. Run any UI airplane-mode CRUD check only in a disposable test session: establish the approved test session while online, switch the AVD/device to Airplane mode, create/edit/delete synthetic vehicles, restart the app, then restore connectivity and confirm the local records remain. No cross-device upload or synchronization is expected. Do not use or delete an existing non-test account.

If these checks fail or no test target is available, retain the failure/NOT RUN status; do not bypass the gate or use a live account to manufacture evidence.

## Phase 04 targeted acceptance closure — 2026-12-14

This current acceptance addendum supersedes older manual-flow status summaries below; deployment history and earlier suite evidence remain for audit.

| Check | Command / environment | Result |
|---|---|---|
| Account deletion failure/restart suite | `:app:testDebugUnitTest --tests com.driveverse.app.core.data.account.AccountDeletionCoordinatorTest` | PASS — fresh Gradle execution, 10 tests, 0 failures/errors. Covers photo/token cleanup retry, Firebase network/delete retry, local cleanup restart without repeating Firebase deletion, and the confirmed-Firebase-success/Room-marker-failure boundary. The durable confirmation receipt recovers target-UID-only cleanup; uncertain network failure does not create a success receipt. |
| Google client-ID fallback | `GoogleSignInSupportTest` and `GoogleClientIdFallbackTest` on SM-S918B | PASS — unit tests 3/3 and isolated device instrumentation 3/3. Missing ID and malformed nonempty ID fail before provider UI; a synthetically simulated provider configuration exception maps to a generic unavailable result, leaves Firebase session unchanged, and does not block email/password. No real provider interaction used the synthetic invalid ID. |
| Manual live FCM sign-out lifecycle | Owner's direct observation of live Firebase RTDB and Account A sign-in | PASS — owner reports the original device registration existed before sign-out, its exact record was absent afterward, Account A signed in again, a new registration appeared under a different key, and the old record remained absent. Keys, tokens and UIDs were not shared or recorded. |
| Automated exact-key FCM instrumentation | `FirebaseSignOutRegistrationAcceptanceTest`; `:app:assembleDebugAndroidTest` | NOT RUN — source and test APK assembly passed, but the connected-device test was not executed. It is not counted as passed; manual owner-reported live evidence above satisfies the acceptance criterion. |
| Live device-token ownership | Prior `FirebaseDeviceTokenLifecycleTest` on SM-S918B with disposable Google account B | PASS for ownership — current registration was found under the signed-in UID; root and other-UID reads were denied; unrelated registrations were preserved; re-sign-in restored registration; synthetic sibling was removed. This did not establish exact prior-key deletion during production sign-out. |
| Hosted A/B private storage | Installed app and hosted private-storage contract, disposable Accounts A and B | PASS — A uploaded/read its own object; B could not read/delete A's path; B's POST could not overwrite/select A's key and produced a B-owned object; each owner could read permitted data. No-auth and malformed Firebase requests returned 401. Test objects were removed through owner-authenticated app flows. |
| Mobile-data auth and role provisioning | SM-S918B; USB disconnected, Wi-Fi off, mobile data on; Account A | PASS — app sign-in and Profile opened. Sanitized hosted request aggregates in the time window showed six provision-firebase-role HTTP 200 responses; no token or identity fields were selected. |
| Mobile-data photo lifecycle | Same cellular-only session, Account A | PASS — app reported photo saved; after normal sign-out/sign-in the photo loaded; removal persisted. Sanitized aggregates showed one private-storage HTTP 201 upload and two HTTP 200 requests. Read-only bucket aggregate after cleanup returned 0 objects. |
| Contact visibility discrepancy | Source review and controlled synthetic UI checks | PASS — new contact appeared, could be removed, sixth contact was rejected at five; all synthetic rows were removed. Room insertion is transactional, observations are owner-UID-scoped and ordered, and the ViewModel reports success only after repository success. The earlier discrepancy did not reproduce; no speculative code change was made. |
| Notification/privacy restoration | Owner-driven phone flow | PASS; test-state cleanup pending — earlier Google-account notification preference/permission and the prior email account's future-sharing default were restored off. Account A's Trip announcements preference and Android notification permission were enabled for the FCM lifecycle test; no notification was sent and no location permission/tracking was enabled. Restore Account A's preference and permission to off. |
| Password reset | Disposable email account | PASS — reset mail arrived, link was opened privately, new password sign-in succeeded, old password was rejected. |
| Account/photo cleanup | Read-only hosted SQL aggregate | PASS — profile-photos object count is 0. No test image remains. |
| Local Phase 04 Edge Function regressions | deno task test; deno check for private-storage and provision-firebase-role | PASS — prior fresh result 45/45; both entrypoints type-check. These suites were not rerun because this closure added no Edge Function code. |
| Prior Android, emulator, SQL, build and lint gates | See dated sections below | Prior evidence retained: Android unit tests 24/24, Firebase emulator assertions 6/6, local Supabase pgTAP 25/25, APK builds/marker scans, lint, and earlier Compose/Room instrumentation. Unaffected suites were not repeated. |
| Phase 04 status | Acceptance matrix and test cases | COMPLETE — all USR-001–USR-012 mandatory criteria have evidence. The owner-reported manual RTDB lifecycle check closes USR-009/USR-012; the unexecuted instrumentation remains explicitly NOT RUN. No cloud resource, secret, IAM, billing or app configuration changed in this closure. The debug APK had previously been reinstalled with `adb install -r`; no explicit `adb uninstall` or app-data-clear command was issued. |

For the cellular-only check, Docker, ADB reverse, local Firebase/Supabase emulators, and local Edge Functions were not needed. The exact FCM instrumentation was not run; the owner manually completed the lifecycle check against live Firebase RTDB. Account A remains signed in, and neither current disposable identity was deleted in this closure.
## Phase 04 final acceptance re-check — 2026-12-13

| Check | Command / environment | Result |
|---|---|---|
| Android unit tests | `:app:testDebugUnitTest --offline --rerun-tasks` with live build properties | PASS — fresh execution, 24 tests, zero failures/errors. |
| Android instrumentation source compilation | `:app:compileDebugAndroidTestKotlin` | PASS — Compose accordion and Room persistence sources compile; not executed on a device in this re-check. |
| Android lint and APKs | `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleRelease --offline` | PASS — debug APK built with the live Firebase/Supabase configuration; release APK built unsigned. APK marker scans found no service-role/service-account/API-key/private-key markers. Debug SHA-256 `470d7e37ba592f41096026d92d29960b8399b15399b0ae277f5bbd76cdcdbbd9`; unsigned release SHA-256 `83c51f7f4d358f68d34194ea9efd08e89e8265e4e434cdc56547808608ae0428`. |
| Firebase Auth/RTDB emulators | `npm --prefix firebase test` against `demo-driveverse` | 6/6 assertions passed. The CLI returned exit code 1 after the assertions because cached CLI credentials/config-store cleanup failed; this is a post-test wrapper error, not a failed assertion. Emulator data is synthetic. |
| Deno security tests and type checks | `deno task test`; `deno check functions/private-storage/index.ts functions/provision-firebase-role/index.ts` | PASS — 38/38 tests; both Phase 04 entrypoints type-check. Coverage includes malformed/expired/wrong-project/revoked/disabled/deleted identities, account lookup failures, owner paths and input validation. |
| Local Supabase pgTAP | Supabase CLI 3.5.0, `supabase test db --local` | PASS — 25/25 against local stack `127.0.0.1:54322`; no reset or volume deletion. CLI notes local is the default. |
| Connected Compose/Room instrumentation | Device/AVD | NOT RUN — no AVD is available. The physical package is currently installed, but previous connected tests (2/2 passed) were followed by an absent-package observation. Reviewed runner configuration and retained logs do not explain that disappearance. To preserve the installed app and its local data, no connected instrumentation was attempted. |
| Physical-device state | Read-only ADB package/permission query and owner-driven live test on `SM-S918B` | PARTIAL — owner completed disposable email/password registration, verification, sign-out and fresh sign-in. The app reported “Signed in”. Device-token cleanup and profile/photo/preferences flows remain unverified. |
| Hosted integration runtime | Version 3 verification, no-Bearer probe, and sanitized log correlation after owner phone sign-in | BLOCKED — `provision-firebase-role` is ACTIVE v3 with `verify_jwt=false`; unauthenticated request returned generic HTTP 401. Authenticated request at 2026-12-14 07:00:42.629 UTC returned 401; stage at .642 UTC was `firebase_account_state_invalid`. In code this means matching UID, not explicitly disabled, but `disabled` not boolean false; revocation validation was not reached. Raw fields were not retrieved. Firebase Admin behavior accepts omitted `disabled`, missing `validSince`, and `auth_time` equal to a present `validSince` boundary. Local correction and tests pass 45/45, both Phase 04 functions type-check, and the change is not deployed. Successful role provisioning and photo lifecycle remain unverified. |
| Firebase/Supabase security and usage | Read-only console, Advisor and catalog/rule review | PARTIAL — see [CLOUD_CONFIGURATION.md](../deployment/CLOUD_CONFIGURATION.md). Firebase IAM was not rechecked because the earlier effective-permission verification remains valid evidence. One Supabase leaked-password Advisor warning remains; native Supabase Email is disabled and Firebase third-party Auth is enabled. |
| Source diff integrity | `git diff --check` | PASS — no whitespace errors after the final acceptance documentation updates. Git reported only its standard line-ending normalization warnings for the working copy. |

The Phase 04 automated local gates passed, but that is not end-to-end acceptance. Registration, Google sign-in, verification/reset UI, profile/contact/privacy flows, photo upload/download/replace/delete, notification toggle/restart and account isolation, FCM token lifecycle, mobile-data independence, and live deletion of a dedicated disposable account remain unverified. Permanent deletion requires explicit owner confirmation. Phase 04 remains IN PROGRESS and Phase 05 is not ready to start.

## Interactive live acceptance history — started 2026-12-13

| Scenario | Method | Result |
|---|---|---|
| Device connection | Read-only ADB, physical `SM-S918B` | PASS — Android API 36; package installed and process running; no ADB reverse configured. |
| USR-001 signed-out Home | Owner tapped Home from the signed-out Profile screen | PASS — owner reports Home opened without sign-in. Follow-up ADB check found DriveVerse foreground with no auth form visible. |
| USR-001 onboarding persistence | Owner swiped away the app from Recents and relaunched it; ADB checked foreground and generic UI labels | PASS — owner reports Home returned; process was running/foreground, with no onboarding or sign-in labels. |
| USR-001 live Skip/navigation | Physical app | BLOCKED — this install already has onboarding completion persisted; no Skip control is reachable. No data clear/reset was attempted. Prior connected Compose test tapped Skip and passed navigation, but that does not count as this live retest. |
| USR-002 blank required fields | Owner submitted the registration form with fields blank | PASS — form remained open and showed required-field validation. |
| USR-002 malformed email/short password | Owner submitted synthetic invalid values (`not-an-email`, `short`) | PASS — owner reports client-side email/password validation blocked submission; no real credentials were used. |
| USR-002 live registration and verification | Owner entered disposable account details privately on the phone and followed the verification email | PASS — owner reported registration completed, email verification succeeded, and the app showed “Email verified”. No account identifier or credential was shared. |
| USR-003 live email/password sign-in | Owner entered the same disposable account privately after sign-out and diagnostic refinement | PARTIAL — owner reported “Signed in”; the authenticated call returned 401 at `firebase_account_state_invalid`, before revocation and claim provisioning. The defect is strict parsing of optional account-state fields contrary to Firebase Admin behavior. Local correction accepts omissions, rejects malformed present values and uses the documented strict-before `auth_time`/`validSince` comparison; deployment awaits separate approval. |
| USR-012 live sign-out screen | Owner tapped Sign out on the verified account | PARTIAL — signed-out screen appeared. FCM/device-token cleanup and Google credential cleanup were not observed. |

The live registration, verification, sign-out and post-v3 fresh email/password sign-in steps are complete. No password, token or account identifier was requested or received. The fixed stage identifies rejection at the `disabled` field check: UID matched, `disabled` was not `true`, but was not explicitly `false`. The raw field was not retrieved, so omission cannot be distinguished from malformed data. Firebase Admin treats an omitted `disabled` field as enabled and an absent `validSince` as no recorded revocation boundary; malformed present values still fail closed. With a valid boundary, `auth_time` strictly before it is revoked, while equality is accepted. Local regression tests pass, but no corrective deployment has occurred.

## Final hosted deployment and device verification — 2026-12-12

| Check | Command / environment | Result |
|---|---|---|
| Hosted migration deployment | Supabase CLI 3.5.0, pinned to `ncxjwirolzxdegvbywxv`; dry-run followed by approved push | PASS — exactly four reviewed migrations applied; local and remote version histories match. No reset or destructive operation. |
| Hosted storage, ACL, and RLS review | Read-only hosted SQL after migration | PASS — profile photo bucket is private and constrained; other four buckets unchanged; rate-limit table has RLS and no direct role grants; `rls_auto_enable()` direct client EXECUTE denied while owner, function body and enabled event trigger remain intact. |
| Supabase Security Advisor | Refreshed after migration | PARTIAL — both helper EXECUTE warnings cleared. One leaked-password protection warning remains; native Supabase Email is disabled and Firebase third-party Auth remains enabled. |
| Hosted secrets | Supabase CLI secret listing and non-disclosing fingerprint comparison | PASS — only `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON` uploaded; fingerprints matched expected local values. Plaintext was not read back; platform Supabase credentials were not overridden. |
| Hosted Edge Functions | Supabase function listing and synthetic unauthenticated/malformed-token probes | PASS — only `private-storage` and `provision-firebase-role` active, both `verify_jwt=false`; the handlers retain Firebase authentication. No-auth and malformed-token probes returned 401; unauthenticated photo read returned 400. Valid-token runtime was not exercised. |
| Android hosted debug APK | `:app:assembleDebug -P firebase.useEmulators=false -P firebase.useLive=true`; APK BuildConfig and marker inspection | PASS — targets live Firebase `driveverse-2bc26` and hosted Supabase; no privileged server credential marker found. SHA-256: `e2609751c9d140e6bef7db87fc47de34410af81e02d141cadcfd0ac03375aeb8`. |
| Connected instrumentation | `:app:connectedDebugAndroidTest` on physical `SM-S918B` | PASS — 2/2 tests: Compose navigation and Room version migration/ownership constraints. After the test run, the app package was absent. Cause and local app-data retention are unknown; no further device action was taken. |
| Free-tier usage | Previously reviewed Firebase Spark and Supabase Free snapshots | No quota refresh in this deployment. Two functions, four migrations, an empty photo bucket and a few smoke-test calls were added; no upgrade or billing change. |
| Overall Phase 04 runtime verification | Hosted Firebase account and profile-photo flows | PENDING — no valid Firebase token was used against hosted functions; live login, Google sign-in, photo lifecycle, and the app's current device install remain unverified. |

At the time of this hosted deployment verification, device recovery/reinstall and live app sign-in were pending. The later APK installation and physical accordion smoke are recorded in the next dated section. Phase 04 remains in progress.

## Notification accordion and APK verification — 2026-12-12

| Check | Command / environment | Result |
|---|---|---|
| Android unit tests | `:app:testDebugUnitTest`; test XML reports | PASS — 24/24 with zero failures/errors. No new JVM unit tests were added for this UI change. |
| Compose/Room instrumentation compilation | `:app:compileDebugAndroidTestKotlin` | PASS — the accordion semantics/interaction/restoration test and isolated Room close/reopen persistence test compile. |
| Connected instrumentation execution | Device test runner | NOT RUN — no AVD was available. Connected tests on the only physical device had previously left the package absent; this request forbids uninstalling the app. |
| Android lint | `:app:lintDebug --offline --no-daemon --max-workers=2` | PASS — completed successfully in 8m06s. Earlier lint attempts stalled and were stopped; the clean offline run completed. |
| Live-config debug APK | `:app:assembleDebug --offline`; BuildConfig, manifest and DEX marker inspection | PASS — application ID `com.driveverse.app`, version `0.1.0`, emulator mode false, Firebase project `driveverse-2bc26`, RTDB project endpoint and hosted Supabase ref/HTTPS URL match. No service-account, service-role, ORS-key or private-key markers found. APK size 75,277,789 bytes; SHA-256 `470d7e37ba592f41096026d92d29960b8399b15399b0ae277f5bbd76cdcdbbd9`. |
| ADB/device/install/launch | `adb devices -l`; `adb install -r`; launcher `com.driveverse.app/.MainActivity` | PASS — authorized Samsung `SM-S918B`; app was absent before install. Install succeeded without uninstall/data-clear; app launched, remained foregrounded, and remained installed. Owner completed sign-in manually on device; no credentials were captured. |
| Physical accordion smoke | Signed-in Profile screen on `SM-S918B` | PASS — collapsed on opening Profile; header expanded and collapsed; all eight category labels and Android notification permission action were present through normal scrolling. No preference toggle was changed. |
| Preference persistence after process restart | Signed-in app | NOT TESTED — no preference was modified, force-stopped, or relaunched for this check. The isolated Room persistence instrumentation test only compiled and was not executed. |
| Cloud/configuration scope | Firebase/Supabase | No configuration, IAM, policy, schema, function, or hosted resource was changed for the accordion work. |

Phase 04 remains in progress. The app is currently installed; notification preference toggle persistence, automated connected execution, remaining Firebase/profile flows, and hosted valid-token behavior are still open.

## Historical hosted pre-deployment verification — 2026-12-12 (superseded)

| Check | Command / environment | Result |
|---|---|---|
| Firebase account-state verification | `deno task test` from `supabase/` | PASS — included active, disabled, deleted, revoked, expired, wrong-project, malformed-token, Firebase OAuth/account-lookup failures, and OAuth token-cache reuse; 38/38 total Deno tests passed. Account state is looked up on every request. |
| Edge Function static checks | `deno check` on four entrypoints historically; current checks on Phase 04 entrypoints | PASS — earlier all-four check remains evidence; current `private-storage` and `provision-firebase-role` checks pass. |
| Firebase Auth/RTDB emulators | `npm test` in `firebase/`, `demo-driveverse` | PASS — 6/6. The Firebase CLI wrapper returned a shutdown/config-store error after the test results; no live Firebase account was used. |
| Revised SQL migration/pgTAP | Local Supabase CLI 3.5.0 | PASS — revised suite passes 25/25 against the existing local stack. No database reset or volume deletion was run. The local stack lacked the hosted `rls_auto_enable` helper, so the transactional test fixture recreated the hosted definition, historical ACL and event trigger before exercising revocation/automatic RLS. It also proves `service_role` can call the rate-limit RPC without direct ledger grants. |
| Android build/unit/lint/device | Gradle wrapper and ADB | BLOCKED — Gradle cache access was denied and distribution download failed at DNS. ADB found no connected device. Previous 24/24 Android unit-test evidence is historical; no current rebuild or device execution was possible. |
| Debug APK configuration/secret markers | Inspect compiled BuildConfig and DEX markers | PASS — the artifact selects live Firebase project `driveverse-2bc26`, emulator mode is false, and no privileged secret marker was found. This does not prove a device has that APK installed. |
| Diff integrity | `git diff --check` | PASS — no whitespace errors. |

At the time of this snapshot no cloud deployment or secret upload had occurred. The project owner later authorized deployment; see the current verification section above. OAuth/IAM and local migration checks remain prior evidence.

## Phase 04 authentication/profile verification — 2026-12-11

| Check | Command / environment | Result |
|---|---|---|
| Android debug/release APKs | Gradle 9.4.1/JDK 21, local cached dependencies; `:app:assembleDebug :app:assembleRelease` | PASS — debug APK and unsigned release APK assembled. |
| Android unit tests | `:app:testDebugUnitTest` | PASS — 24/24, including account input validation, safe auth error mapping, and account deletion cleanup/retry failure paths. |
| Android lint | `:app:lintDebug` | PASS — five non-fatal advisories, all in unchanged Android files. |
| Android instrumentation sources | `:app:compileDebugAndroidTestKotlin` | PASS — Compose navigation and Room migration/contact-boundary test sources compile. The Compose test rule emits a deprecation warning. |
| Android instrumentation/device execution | `adb devices -l` | NOT RUN — no emulator or physical device is attached; Room migration and Compose tests were not executed. |
| Firebase Auth and RTDB emulators | `npm test` in `firebase/`, `demo-driveverse`, Auth and Database emulators | PASS — 6/6 (one Auth flow test and five RTDB rules tests). A non-elevated run timed out opening the local hub; the authorized localhost-enabled run passed, and both emulators shut down afterward. |
| Supabase Edge Function compatibility | `deno task test`; `deno check` on four entrypoints | PASS — 30/30 Deno tests and all four entrypoints type-check; Phase 04 added no Edge Function, SQL migration or client profile API. |
| Private profile-photo runtime | Local Android + Edge/Storage service | NOT RUN — the profile-photo adapter reuses the existing owner-checked endpoint; no photo upload was attempted and no remote function was deployed. |
| Secret/config exclusion | Tracked-path scan, source/docs credential-pattern scan, debug/release APK marker scan | PASS — no privileged credential paths/markers found; local Gradle home is ignored. |
| Diff integrity | `git diff --check` | PASS. |
| Remote services | Deployment | NOT AUTHORIZED — no remote project, billing, rules, schema, identity or function was changed. |

Phase 04 profile/preferences/contacts remain in Room under Firebase UID ownership, matching the approved database design. Profile photo storage is the only reused remote API surface. Google provider flow, Android notification behavior, Room migration runtime and private-photo end-to-end behavior remain unverified without a device/local Edge runtime.

## FCM validation-only contract fix — 2026-12-11

| Check | Command / environment | Result |
|---|---|---|
| Edge Function tests | `deno task test` from `supabase/` | PASS — 30/30, including validation-only request shape, token/recipient rejection, FCM request payload, error classification and token redaction. |
| Edge Function type checks | `deno check` on all four entrypoints | PASS — all four entrypoints type-check. |
| Edge Function formatting | `deno fmt --check` on changed TypeScript files | PASS. |
| Local Edge Function logs/runtime | Docker logs and restart of the local Edge runtime | Pre-restart logs had no reproduced request-level HTTP 400 or FCM diagnostic. After the requested restart, the Edge runtime was absent from Docker and the function endpoint was unreachable; Supabase CLI is unavailable to recreate it. |
| Android unit/build | Gradle 9.4.1 wrapper with workspace-local Gradle home | BLOCKED — `services.gradle.org` DNS lookup failed; Android adapter test and build did not run. |
| Android device | `adb devices -l` | BLOCKED — ADB daemon could not start on port 5037; connected-device state is unknown. |
| Real-token FCM validation and delivery | Authenticated Android device and local/hosted Edge Function | NOT RUN — no device ID token or registration token was read; no OAuth exchange or FCM request/send occurred. This checkout's debug config defaults to `demo-driveverse`, and the verification harness UI is not in source. |

Source review found that the old Edge Function returned HTTP 400 for non-empty request bodies before reaching FCM, and converted upstream FCM errors to HTTP 503. The precise request body from the reported device failure was unavailable, so this diagnosis has not been reproduced against that request. The function now accepts only `{}` for test send or `{"validate_only":true}` for validation; it selects tokens from the authenticated UID's RTDB path and returns sanitized FCM diagnostics. No cloud resource, RTDB rule, IAM permission, or billing setting was changed.

## Phase 03 execution record — 2026-12-09

| Check | Command / environment | Result |
|---|---|---|
| Android compile and unit tests | Gradle 9.4.1/JDK 21 staged writable checkout; `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug` | PASS — debug APK assembled; 12/12 unit tests; lint task successful. OneDrive denied build output writes in the project checkout, so validation ran from a staged copy. |
| Android APK configuration scan | Staged debug APK and generated BuildConfig | PASS — no ORS key, service-account marker/private key, or Supabase service-role field. BuildConfig selected `demo-driveverse`; public client fields only. |
| Firebase RTDB rules | `npm test` from `firebase/`, Auth and RTDB emulators under `demo-driveverse` | PASS — 5/5 tests; emulator project isolation was explicit. |
| Supabase Edge Functions | `deno task test` from `supabase/` | PASS — 26/26 tests, including daily/per-minute account and user caps, cache reuse/expiry, invalid quota rejection and sanitized 429 behavior. |
| Edge Function entrypoint types | `deno check` on all four `functions/*/index.ts` files | PASS — all four entrypoints type-check after resolving strict `BodyInit` and limiter-scope types. |
| Supabase SQL security | `supabase test db` from `supabase/` | PASS — local stack started; the SQL plan declares 13 pgTAP assertions and command exited successfully. No database reset or volume deletion was performed. |
| Local Supabase Function/API runtime | `supabase functions serve --env-file supabase/functions/.env`; read-only PostgREST probe | PASS — all four functions served; unauthenticated requests to all four returned 401; zero-row local rate-limit table query returned 200. |
| Firebase/IAM/remote connectivity | Read-only probes | BLOCKED — Firebase service-account JSON is an empty object; IAM effective/direct/inherited grants cannot be verified. Outbound DNS failed for current Firebase and hosted Supabase probes; prior same-day Spark/Free and remote checks are historical, not refreshed here. |
| Live FCM and device/instrumentation | No intended development device/token or AVD available | PENDING — no real notification was sent; authenticated live RTDB and on-device/instrumentation tests were not run. |
| Live OpenRouteService | No direct provider call in this review | NOT RUN — handler-level mock tests cover caps, caching and 429 mapping; account-specific remote quotas remain unverified. |

Android validation ran from a staged writable copy because OneDrive denied generated build writes in the repository. Gradle selected provisioned JDK 21. The final staged run passed the 12 unit tests, lint and debug assembly; the APK secret scan passed. No emulator AVD or connected device was available. Test cases for the 177 planned business features remain specifications and are not covered by these infrastructure tests.

## FCM verification attempt — 2026-12-09

| Check | Command / environment | Result |
|---|---|---|
| Supabase Edge Function/security unit tests | `deno task test` from `supabase/` | PASS — 26/26, including Firebase ID-token validation, allowlist/self-scope behavior and rule-checked lookup of only the caller's Android tokens. |
| ADB device and authorization | `adb devices -l` on ports 5037 and 5039 | BLOCKED — the ADB server failed to start; device enumeration and authorization state are unknown. |
| Current Android debug build | `:app:assembleDebug :app:testDebugUnitTest`, Gradle wrapper 9.4.1 | BLOCKED — Gradle distribution download failed with DNS resolution error. No fresh build or installation occurred. |
| Android notification permission and delivery | Physical device | NOT VERIFIED — unavailable through ADB; no token, authenticated UID match or foreground/background receipt was checked. |
| Supabase local Edge runtime | Supabase CLI and Docker Desktop | BLOCKED — Supabase CLI is unavailable; Docker API access returned permission denied. No local Edge Function request was made in this attempt. |
| Firebase identity/IAM and FCM v1 validation | Dedicated service account | BLOCKED — configured JSON is unusable, so identity, effective/direct/inherited permissions and HTTP v1 `validate_only` could not be checked. No message was sent. |
| Development UID alignment | Root and Edge Function env files | BLOCKED — each has one syntactically valid UID, but the allowlists differ and no device-authenticated UID is available for comparison. |

Static review confirms the notification sender authenticates Firebase ID tokens before applying the development allowlist and reads only the caller's RTDB token path. Current Deno tests pass. The test endpoint sends `MILESTONE`, while Android displays “Trip milestone” with a generic body; this does not match the requested test copy. FCM delivery remains **NOT VERIFIED**. The preceding Phase 03 execution table records earlier successful staged checks and should be read as historical evidence, not as a fresh build in this attempt.

- Unit: domain use cases, validators, expense arithmetic, permission/freshness policies.
- Integration: Room migrations, repositories, offline retries/idempotency, account isolation.
- UI: Compose states, TalkBack, large text, permission denial, offline/stale/error.
- Firebase rules: Emulator Suite default-deny, member/leader and outsider/cross-trip/self-promotion cases before access.
- Supabase only if approved: token signature/issuer/audience/expiry, RLS and private-file isolation.
- Security/privacy: replay/guessing, secret scans, consent, retention/deletion.
- Device/performance: battery, background limits, GPS/network failures, voice NAT.
- Quota: Spark/provider boundaries and no-paid fallback.

Record command, environment, date, evidence and defect IDs before marking a case passed.


## Phase 05 M3 verification

M3 **GO** for VEH-009–VEH-013 on 2026-12-15. Final results were 55 JVM tests, 6 local Firebase Emulator assertions, 44 selected instrumentation tests and 8 supplemental device acceptance methods, all passed. Debug builds and lint passed with 0 lint errors and 10 warnings. Physical delivery, tap navigation, permission and preference gates, lifecycle, offline persistence, account isolation and deletion were verified on SM-S918B. See [M3 verification](PHASE_05_M3_VERIFICATION.md) for commands, earlier failures and limitations. Historical M2 exclusions remain open.
