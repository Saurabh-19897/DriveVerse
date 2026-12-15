# Master Progress Tracker

Phase 05 is **COMPLETE**. M1–M3 passed for VEH-001–VEH-013. M4 is **GO** and VEH-014 is **PASS**. Final Phase 05 decision is **GO**. See [M4 verification](../testing/PHASE_05_M4_VERIFICATION.md) and [final acceptance](../testing/PHASE_05_FINAL_ACCEPTANCE.md).

## Phase tracking

| Phase | Status | Evidence / remaining work |
|---|---|---|
| 01 — Documentation and repository foundation | Documentation baseline present locally | Canonical documentation and traceability exist. GitHub owner/URL and remote setup remain unresolved in the legacy progress record. |
| 02 — Android foundation and design system | IMPLEMENTED | Android foundation and five-tab Compose design system are in `android/`. `assembleDebug`, `testDebugUnitTest`, `lintDebug`, and `compileDebugAndroidTestKotlin` passed. Instrumentation tests were not run because no emulator or device was available. No Firebase/Supabase resources are configured. |
| 03 — Hybrid cloud integration and infrastructure foundation | COMPLETE (2026-12-11) | Project-owner completion status for the approved local integration foundation. Deno tests pass 38/38 and all four Edge Function entrypoints type-check. Service-account OAuth and the required effective IAM permissions were verified; no additional IAM grant was made. Phase 04's scoped hosted resources are recorded below. Real-token feature behavior and device FCM delivery remain unverified. |
| 04 — Authentication and user management | COMPLETE (2026-12-14) | All mandatory USR-001–USR-012 criteria passed. Live email/Google auth and provisioning, profile/contact/privacy/notification acceptance, private A/B storage, mobile-data photo lifecycle, offline Home/Profile, account-deletion recovery (10/10), and Google failure handling (3/3 unit plus 3/3 instrumentation) are recorded. The owner manually verified exact live RTDB registration removal and re-registration with a different key. The separate exact-key instrumentation was not run. |
| 05 — Vehicle management | COMPLETE | VEH-001–VEH-013 PASS. VEH-014 PASS. [Final acceptance](../testing/PHASE_05_FINAL_ACCEPTANCE.md) |

Phase 02 preview destinations and Phase 03 security controls remain. Phase 04 is complete. Phase 05 is COMPLETE; M4 is GO.

### Phase 05 integrated closure — 2026-12-15

**GO. Phase 05 is COMPLETE.** All VEH-001–VEH-014 requirements remain PASS. The integrated Samsung Auth Emulator workflow passed all five phases, including application-startup deletion recovery. Fresh scoped regression passed 109 checks with zero failures. The ten hosted procedures remain NOT APPLICABLE. See [final acceptance](../testing/PHASE_05_FINAL_ACCEPTANCE.md). Phase 06 remains NOT STARTED and requires owner authorization.

### Earlier M4 and final acceptance assessment — 2026-12-15

Phase 05 is **COMPLETE**. M1–M3 passed for VEH-001–VEH-013. M4 is **GO** and VEH-014 is **PASS**. Final Phase 05 decision is **GO**. See [M4 verification](../testing/PHASE_05_M4_VERIFICATION.md) and [final acceptance](../testing/PHASE_05_FINAL_ACCEPTANCE.md).

### Phase 05 M3 closure — 2026-12-15

Historical M3 **GO** for VEH-009–VEH-013. Final scoped verification passed 55 JVM tests, 6 Firebase Emulator assertions, 44 selected device tests and 8 supplemental device checks. Physical notification delivery, tap navigation, lifecycle, offline persistence and account cleanup were verified on SM-S918B. A migration foreign-key defect and stale UI assertion were fixed and rerun. Build and lint passed with 0 lint errors and 10 warnings. See [M3 verification](../testing/PHASE_05_M3_VERIFICATION.md) for evidence and limitations. Phase 05 remains IN PROGRESS. At that gate, VEH-014 and M4 required owner authorization.

### Phase 05 M2 implementation — 2026-12-15

VEH-005–VEH-008 **PASS** and M2 is GO. Room v4, private document files, fuel logs, derived mileage and canonical odometer history are implemented. Verification passed 46 JVM tests, 33 selected device tests, 5 temporary device checks and 6 local emulator assertions. See [M2 verification](../testing/PHASE_05_M2_VERIFICATION.md) for limits. Phase 05 remains IN PROGRESS and M3–M4 require owner authorization.

### Phase 05 M1 closure — 2026-12-15

M1 **GO** for VEH-001–VEH-004: 39/39 JVM tests, 27/27 selected device instrumentation tests and 6/6 Firebase Emulator assertions passed. Debug build and lint passed (0 errors, 7 warnings). Offline CRUD/restart and disposable-account deletion passed on SM-S918B using the local Auth emulator. Phase 05 remains IN PROGRESS; M2–M4 require separate authorization. See [detailed evidence](../testing/PHASE_05_M1_VERIFICATION.md).

### Earlier Phase 05 M1 checkpoint — 2026-12-15 (superseded by closure above)

- M0 documentation is complete. M1 implementation for VEH-001–VEH-004 remains in progress. The app now has vehicle domain validation, a Room v2→v3 schema/migration, UID-scoped transactional repository operations, initial-odometer persistence, Hilt wiring, garage/add/edit/detail/delete flows, typed navigation and Home garage integration. Phase 05 remains IN PROGRESS; no VEH requirement is marked PASS.
- Fresh local checks: `:app:testDebugUnitTest` passed **38/38** (0 failures/errors/skips); `:app:compileDebugAndroidTestKotlin` passed; `:app:assembleDebug` passed; `:app:lintDebug` passed with **0 errors and 7 warnings**. The new Home composable's modifier-order warning was fixed; remaining warning details are in [TEST_STRATEGY.md](../testing/TEST_STRATEGY.md).
- Firebase Auth/RTDB Emulator assertions passed **6/6** on 2026-12-14, including owner denial and locked future-business-path rules. The test script returned success, but the outer Firebase CLI exited 1 during local cached-config/update-check cleanup after noting unavailable network and invalid local CLI credentials; no live cloud endpoint or resource was used.
- Room migration, cascade deletion, repository account-isolation and Compose UI instrumentation sources compile but have not run. `adb devices -l` did not return within 10 seconds and was interrupted; the Android Emulator executable and local AVDs are absent, so no Android target was confirmed. Physical offline/restart CRUD and connected instrumentation remain NOT RUN. No existing account was deleted and no device was installed, cleared or otherwise changed.
- **Acceptance status:** VEH-001–VEH-004 remain IN PROGRESS; all acceptance cases remain unpassed pending Room/Compose instrumentation and required offline/account-lifecycle evidence. VEH-005–VEH-014 remain NOT STARTED and unauthorized. M2 is not ready to begin; M1 closure is NO-GO until its mandatory evidence is collected.

### Phase 04 targeted acceptance closure — 2026-12-14

- **Status: COMPLETE as of 2026-12-14.** All mandatory USR-001–USR-012 criteria have evidence; the refreshed matrix records all twelve as PASS. Owner-reported manual live Firebase RTDB verification established the original Account A registration existed before sign-out, was absent afterward, and remained absent after a successful sign-in created a new registration with a different key. The exact-key Android instrumentation harness was not run and is not counted as passed. Phase 05 remains NOT STARTED and unauthorized.
- Live hosted A/B storage authorization passed: owner upload/read succeeded; cross-user read/delete were denied; a cross-user upload could not choose the other owner's key; no-auth and malformed-token requests returned 401. The new Account A mobile-data photo upload succeeded, loaded after sign-out/sign-in, and was removed; read-only bucket count is 0.
- Cellular-only testing on SM-S918B passed with USB disconnected and Wi-Fi off: Account A signed in, Profile opened, and authenticated hosted provisioning succeeded. Sanitized request aggregates showed six provision-firebase-role 200s, one private-storage 201 and two private-storage 200s in the test window. No identifiers, URLs, or tokens were selected.
- Prior RTDB tests verified owner scope, cross-UID denial, unrelated-registration preservation, next-sign-in restoration, and synthetic sibling cleanup. The owner has now manually verified against live RTDB that Account A's original registration existed before sign-out, was removed, and remained absent after sign-in created a distinct new key. This manual observation closes the exact-key cleanup criterion; `FirebaseSignOutRegistrationAcceptanceTest` remains NOT RUN.
- Account deletion recovery suite freshly passed 10/10. The fault-injection case confirms Firebase deletion followed by a failed Room completion marker is recovered from a durable UID-keyed confirmation receipt, without repeating Firebase deletion or removing another UID's data. A network error is not treated as confirmed deletion. If both local confirmation writes fail after Firebase succeeds, recovery remains pending rather than assuming success.
- Google failure harness passed 3/3 unit tests and 3/3 SM-S918B instrumentation tests for missing ID, malformed ID, and a synthetically simulated provider configuration exception. Errors remain generic, no Firebase session is created, and email/password sign-in remains available. No real Google provider interaction was made with an invalid OAuth client ID. Password reset completed end to end; old password was rejected. Synthetic contact visibility issue did not reproduce after source review and controlled add/list/remove tests.
- The earlier Google test account's Trip announcements preference and Android notification permission were restored off; the prior email account's future-sharing default was restored off. Account A's Trip announcements preference and Android notification permission were enabled for the manual lifecycle test; no notification was sent and no location permission was granted. Restore Account A's test preference and permission to off to return that disposable account to its original state. All synthetic contacts/photos were removed.
- No deployment, migration, secret, IAM, or plan change occurred during this targeted closure. No explicit `adb uninstall` or app-data-clear command was issued. After the earlier instrumentation run left the package absent, the live-config APK was reinstalled with `adb install -r`; Account A then signed in and reported notification registration active. Neither current disposable identity was deleted.
### Phase 04 final acceptance review — 2026-12-13

- **Status: IN PROGRESS; closure recommendation: NO-GO.** Only USR-001–USR-012 are authorized. Existing implementation and prior deployment evidence remain intact; no Phase 05 code/resources, cloud changes, IAM grants, plan upgrades or account deletion occurred during this review.
- Android unit tests were freshly executed and passed **24/24**. The revised local Supabase pgTAP suite was freshly executed against the existing local stack and passed **25/25** without a reset. Deno tests remain **38/38** with both Phase 04 Edge Function entrypoints type-checked. Firebase emulator assertions were **6/6**, though the CLI process returned a post-test cached-credential/config-store shutdown error. Debug and unsigned release builds, instrumentation-source compilation and lint passed; debug and release APK secret-marker scans were clean.
- No AVD is available. Prior connected instrumentation artifacts contain 2/2 passing tests, and the current read-only device check confirms `com.driveverse.app` is installed. The earlier app absence was not explained: reviewed Gradle configuration uses the standard runner, has no Orchestrator/clear-package option or repository uninstall task, and saved test logs contain no uninstall/clear marker. The cause and local-data retention remain unknown; no physical instrumentation was attempted and no app data was cleared or uninstalled.
- The owner completed disposable email/password registration, email verification, sign-out and fresh sign-in on the phone. Firebase UI reported success, but the subsequent hosted `provision-firebase-role` request returned HTTP 401, leaving authenticated Supabase behavior blocked. Earlier physical smoke verified accordion collapse/expand, the eight notification categories and permission action. No category was toggled, so preference persistence, account isolation and notification-token lifecycle remain open. Google flow, reset, profile/contact/privacy UI, photo lifecycle, offline behavior and disposable-account deletion have not met live acceptance.
- Read-only hosted refresh shows Firebase Spark and Supabase Free remain selected. Security Advisor has no remaining helper-EXECUTE findings; one leaked-password-protection warning remains. Native Supabase Email is disabled and Firebase third-party Auth is enabled, making that warning non-applicable to the configured DriveVerse login path while it remains an Advisor finding. Current plan meters and caveats are recorded in [CLOUD_CONFIGURATION.md](../deployment/CLOUD_CONFIGURATION.md). Hosted valid-token behavior is not verified: sampled requests were unauthenticated 401 responses.
- **Closure gates:** user-assisted live Firebase flows (including identifying the provider without sharing credentials), account-specific profile/preferences behavior, a complete authenticated private-photo lifecycle, notification toggle/restart persistence and restoration, safe sign-out/token cleanup, and a disposable-account deletion test only after explicit deletion confirmation. Repeat connected instrumentation only on an available AVD or after identifying a safe runner approach that preserves the installed phone app. Phase 05 remains NOT STARTED and is not ready to begin until Phase 04 exit criteria are accepted.

### Interactive live acceptance checkpoint — 2026-12-13

- Physical device check: `SM-S918B`, Android API 36, app installed and running, no `adb reverse`. Signed-out Home opens without an authentication prompt and remains at Home after the owner swiped the app from Recents and relaunched it. ADB independently confirmed DriveVerse foreground and no onboarding/sign-in labels after restart.
- Onboarding Skip cannot be reached in this installation because its completion state is already persisted. No app data was reset. The earlier connected Compose test did tap Skip and pass navigation; live Skip remains untested.
- Registration validation and live disposable email/password registration/verification passed. The owner signed out and signed in after each authorized diagnostic rollout; latest v3 request at 2026-12-14 07:00:42.629 UTC returned 401, with safe stage `firebase_account_state_invalid` at .642 UTC. The code had matched `localId`, did not see `disabled=true`, and rejected because `disabled !== false`; revocation was not reached. Official Firebase Admin behavior accepts omitted `disabled` and absent `validSince`, and accepts `auth_time` equal to a present `validSince` boundary. The exact live field representation was not read. The local fix accepts documented omissions, rejects malformed present values, and rejects tokens whose `auth_time` is strictly before a valid boundary. Deno 45/45, both Phase 04 function type-checks and `git diff --check` pass. Remote `private-storage` v1 contains the same old strict parser and is affected. No corrective code is deployed; separate approval is needed for both functions.

### Earlier same-day corrective deployment checkpoint — 2026-12-14 (superseded by the acceptance closure above)

- After the owner's explicit authorization, deployed only `provision-firebase-role` v4 (previous v3) and `private-storage` v2 (previous v1) to Supabase project `ncxjwirolzxdegvbywxv` using Supabase CLI 3.5.0. Both are ACTIVE and retain `verify_jwt=false`; application-level Firebase authentication, account-state/revocation checks, and ownership enforcement remain mandatory. No migration, secret, IAM, billing, APK, or unrelated function change was made.
- Fresh local verification: Deno suite **45/45**, both Phase 04 function type-checks, and `git diff --check` passed. Missing-Authorization and fixed malformed-Bearer probes returned HTTP 401 for both functions. Read-only catalog check confirmed `profile-photos` remains private (`public=false`).
- The owner signed out and back in on `SM-S918B`. Sanitized request metadata showed `provision-firebase-role` HTTP 200, followed by the app's successful authenticated role flow. Only the non-sensitive `role=authenticated` claim was read; no token, UID, subject, email, object path, or credential was inspected. The owner selected a disposable test image and reported “Profile photo saved.” The hosted `private-storage` request returned HTTP 201. An aggregate-only hosted check found one new object under the `profile_photo/` owner-scoped prefix; no object identifier was retrieved.
- At this checkpoint (before the final acceptance closure), the owner closed and reopened DriveVerse from Recents and confirmed the uploaded photo still displays. Local restart persistence passed. The owner replaced it with a different disposable image; the app again reported “Profile photo saved.” The hosted owner-prefix object count remained 1 (baseline 1 before replacement); uploads use unique random object names, supporting cleanup of the prior object without reading either key. After normal sign-out cleared the local photo cache, the owner signed in again and confirmed the photo loaded. Sanitized aggregates recorded one authenticated `private-storage` GET (HTTP 200) and one signed-object request (HTTP 200); no signed URL or object path was read. The owner removed the image; the app reported “Profile photo removed,” aggregate count fell to 0, and after app restart the photo remained absent. Sanitized function logs show two DELETE responses with HTTP 200 in the replacement/removal test window. At that point cross-user denial, token cleanup inspection, and Google invalid-client-ID handling remained open. Later A/B storage results and manual FCM key-removal verification are recorded in the current acceptance closure above.

### Historical hosted Phase 04 pre-deployment snapshot — 2026-12-12 (superseded by deployment record below)

This snapshot records the state before the deployment authorized later on 2026-12-12. The deployment outcome and current status are recorded in the next section.

- Read-only hosted checks still show three Security Advisor warnings. Catalog evidence: `public.rls_auto_enable()` is a zero-argument `SECURITY DEFINER` event-trigger function owned by `postgres`, with `search_path=pg_catalog`; `ensure_rls` is enabled for end-of-DDL table creation and invokes it. The helper is not an extension member and no repository migration creates it, so evidence indicates a project-created helper rather than a Supabase platform-managed trigger. Its exact creator is unknown. The ACL grants `PUBLIC`, `anon`, `authenticated` and `service_role` EXECUTE; no role-membership path gives anon/authenticated access to the owner. The function body catches/logs errors without rethrowing, which remains a fail-open risk if RLS activation itself fails.
- Prepared `20261210000000_restrict_rls_auto_enable_execute.sql` to revoke EXECUTE from `PUBLIC`, `anon`, `authenticated` and `service_role` only. Owner execution and the existing function body/event trigger remain unchanged. This migration has not been applied remotely; the two function warnings therefore remain until an approved migration deployment and advisor refresh.
- The Supabase Auth Email provider and global sign-up are enabled; email confirmation is enabled. A read-only aggregate query found one Auth account with email-provider metadata. Android sign-in code uses Firebase Auth and does not call Supabase password sign-in, but the account’s owner/use is unknown. Supabase Free does not include leaked-password protection. Keep that warning applicable and do not disable the provider until the existing account is reviewed. Firebase third-party Auth is separate and remains enabled. See [Supabase third-party Auth](https://supabase.com/docs/guides/auth/third-party/overview) and [Firebase Auth integration](https://supabase.com/docs/guides/auth/third-party/firebase-auth).
- The old combined migration is split into `20261208000000_driveverse_private_profile_photos.sql`, `20261209000000_driveverse_shared_rate_limits.sql`, `20261210000000_restrict_rls_auto_enable_execute.sql` and `20261212000000_restrict_rate_limit_table_grants.sql`. Phase 04 photo storage touches only `profile-photos` (private, 2 MiB, JPEG/PNG/WebP) with a restrictive direct-client policy. The separate shared limiter stores hashed subjects and request windows; no role has direct table grants, and `service_role` retains only EXECUTE on the SECURITY DEFINER RPC. It adds no profile/trip/business data. No other bucket is changed, and `route-provider`/`test-notification` remain undeployed.
- Local Supabase CLI 3.5.0 started successfully. The local history already contained migration version `20261208000000`; versions `20261209000000`, `20261210000000` and `20261212000000` were applied locally. The local database lacks the hosted `rls_auto_enable` helper, so the pgTAP transaction used a test-only fixture copied from the hosted definition, simulated its old grants, revoked them, and verified anon/authenticated denials, enabled `ensure_rls`, automatic RLS on a new public table, and ordinary owner reads/writes. Revised pgTAP passed **25/25**, including zero direct rate-limit table grants for `service_role` and successful RPC execution under that role. No database reset or volume deletion was run.
- Full Deno suite passed **38/38**; `deno check` passed for `private-storage` and `provision-firebase-role`. Source review and tests confirm both handlers verify Firebase ID token signature/project/time/UID, Firebase account existence/disabled/revocation status, and fail closed. `private-storage` derives the hashed owner prefix from the verified UID and checks requested paths against it. Gateway `verify_jwt=false` is required for Firebase token compatibility; handler-level Firebase authentication remains mandatory.
- The hosted secret-name list includes Firebase project ID, database URL, service-account JSON and development UID variables, plus ORS values. For these two Phase 04 functions, only `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON` are custom secrets; platform-provided `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` must not be overridden. Database URL, development UID and ORS values belong to functions outside this deployment. Local service-account OAuth and the three effective permissions were verified earlier; hosted secret values and runtime remain unverified. No secret was uploaded.
- Pinned hosted dry-run completed with target `DriveVerse` / `ncxjwirolzxdegvbywxv` (`production`) and listed exactly four scoped migrations. `dryRun=true`; nothing was applied. Previous read-only usage review showed Supabase Free and Firebase Spark usage within reviewed included limits; dashboard refresh can lag. No upgrade or billing change was made.
- **Deployment recommendation: NO-GO as of this review.** The hosted ACL remediation is prepared but awaits explicit deployment approval, and the leaked-password warning remains applicable while the native Email provider is enabled and one account exists with unknown ownership/use. Hosted secret/runtime checks are post-deployment verification, not pre-deployment gates. No remote migration, function, bucket, secret, Auth provider, IAM, or billing change occurred.

### Hosted Phase 04 deployment and verification — 2026-12-12

- Target was confirmed as Supabase project `ncxjwirolzxdegvbywxv` (`ACTIVE_HEALTHY`, Free) and Firebase project `driveverse-2bc26` (Spark). Native Supabase Email authentication was disabled while Firebase third-party Auth remained enabled; the existing Supabase Auth user was retained. No Firebase provider, IAM, billing, or plan change was made.
- Applied exactly four reviewed migrations: `20261208000000_driveverse_private_profile_photos.sql`, `20261209000000_driveverse_shared_rate_limits.sql`, `20261210000000_restrict_rls_auto_enable_execute.sql`, and `20261212000000_restrict_rate_limit_table_grants.sql`. The remote migration history matches these local versions. The `profile-photos` bucket is private, limited to 2 MiB and JPEG/PNG/WebP; the restrictive policy blocks direct client access. The other four existing private buckets retain their prior settings. The shared rate-limit table has RLS enabled and no direct role grants; `service_role` can execute only the limiter RPC. `rls_auto_enable()` still has its existing owner, definition and event-trigger relationship, while direct client EXECUTE is denied; `ensure_rls` remains enabled.
- Refreshed hosted Security Advisor findings: the two `rls_auto_enable()` EXECUTE warnings cleared. One warning remains: Supabase Auth leaked-password protection is disabled. Native Supabase Email is disabled, Firebase third-party Auth is enabled, and the app uses Firebase authentication, so the warning does not apply to DriveVerse's configured login path. Keep the dashboard warning recorded; the project is not warning-free and the Free plan does not provide this protection.
- Uploaded only `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON` from the locally verified credential using a protected temporary environment file; the file was removed afterward. A non-disclosing fingerprint comparison matched both hosted values to the local expected values. Platform-provided `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` were not overridden. No secret values are recorded here.
- Deployed only `private-storage` and `provision-firebase-role`; both are active with gateway `verify_jwt=false` for Firebase token compatibility. Mandatory application-level Firebase signature/project/time/UID checks, account existence/disabled/revocation checks, and resource ownership validation remain in the handlers. `route-provider` and `test-notification` remain undeployed. Unauthenticated and malformed-token probes returned HTTP 401 for both functions; an unauthenticated profile-photo read returned HTTP 400 (denied). No valid Firebase token or photo lifecycle was exercised against the hosted runtime.
- The hosted debug APK was built with live Firebase and the hosted Supabase URL. APK: `android/app/build/outputs/apk/debug/app-debug.apk`; SHA-256: `e2609751c9d140e6bef7db87fc47de34410af81e02d141cadcfd0ac03375aeb8`. The APK was installed on a connected `SM-S918B` device. `:app:connectedDebugAndroidTest` passed both tests (Compose navigation and Room migration). After instrumentation, Android package queries found `com.driveverse.app` absent; whether the test runner uninstalled it is unknown. Local app-data retention is also unknown. No further device command, reinstall or recovery was attempted.
- The previous free-tier review remains the basis for quota status; this deployment added two Edge Functions and four migrations, an empty private profile-photo bucket, and only a few smoke-test requests. No quota refresh was run and no upgrade, billing change, or extra IAM grant was made.
- **Phase 04 remains IN PROGRESS.** The owner accepted a fresh device install; the updated APK is now installed and launched, with accordion smoke results below. Overall readiness remains NO-GO for sign-off until valid-token hosted/runtime plus remaining app flows are verified. Do not infer Phase 04 completion from the successful deployment or earlier instrumentation tests.

### Notification preferences accordion and APK — 2026-12-12

- Converted the signed-in Profile notification panel into a Material 3 card accordion. It starts collapsed, toggles from the full header, exposes expanded/collapsed accessibility state, rotates the chevron, and animates content expansion/collapse. The existing eight categories, labels, Room-backed ViewModel callback, and Android notification permission action remain unchanged. Expansion uses `rememberSaveable` for configuration recreation.
- Added Compose tests for default/click/collapse behavior, all category labels, a toggle across collapse/re-expansion, Android permission callback, accessibility semantics, and saveable expansion restoration. Added an isolated Room close/reopen persistence test. All instrumentation sources compile; connected execution was not run because only the user's physical device was available and the previous connected-test runner had left the app uninstalled. No AVD was available, and this request forbids uninstalling the app.
- `:app:testDebugUnitTest` report files show **24/24** passing (the current change adds no JVM unit tests). `:app:compileDebugAndroidTestKotlin`, `:app:lintDebug`, and `:app:assembleDebug` completed successfully with live Firebase/Supabase build flags. Lint completed in 8m06s. No connected instrumentation suite was executed for this update.
- The new APK is `android/app/build/outputs/apk/debug/app-debug.apk`, application ID `com.driveverse.app`, version `0.1.0`, size **75,277,789 bytes**, SHA-256 `470d7e37ba592f41096026d92d29960b8399b15399b0ae277f5bbd76cdcdbbd9`. BuildConfig selects Firebase `driveverse-2bc26`, emulator mode false, Firebase RTDB `driveverse-2bc26-default-rtdb.asia-southeast1.firebasedatabase.app`, and Supabase `ncxjwirolzxdegvbywxv` at its hosted HTTPS endpoint. The APK scan found no service-role, service-account, ORS-key, private-key, or private-key-field markers.
- ADB was unavailable under the sandbox and worked with host access. Device `SM-S918B` was authorized; `com.driveverse.app` was absent before install. `adb install -r` succeeded; the actual launcher `com.driveverse.app/.MainActivity` launched successfully, the process remained active, and the package remained installed. No uninstall or data-clear command ran. The owner manually completed Firebase sign-in on the phone; no credential was requested or captured.
- Physical smoke confirmed the collapsed header, expanded content, all eight notification categories across normal vertical scrolling, the Android notification permission control, then a return to collapsed state. No toggle was changed, so app-level preference persistence across process restart was not physically verified. The current revision's Compose and Room instrumentation tests remain **NOT RUN**; their compilation is PASS. Earlier unrelated navigation and Room migration instrumentation passed 2/2.
- No Firebase/Supabase configuration, security rule, cloud resource, or deployment was changed during the accordion work. Phase 04 remains **IN PROGRESS** until the newly added instrumentation tests and preference-persistence check execute safely, and the remaining mandatory Phase 04 live flows pass.

### Phase 04 requirement status — 2026-12-11

| Feature ID | Implementation status | Tests/evidence | Remaining verification |
|---|---|---|---|
| USR-001 | IMPLEMENTED — existing splash/onboarding reused; sign-in is not forced | P04-001 | Connected Compose navigation test passed; account-free Home and destination navigation were exercised. |
| USR-002 | IMPLEMENTED — email registration and login | P04-002, P04-003 | Validator unit and Auth Emulator flows passed; Android UI runtime awaits a device. |
| USR-003 | IMPLEMENTED — email/password, verification, reauthentication | P04-003 | Live valid sign-in/provisioning passed; wrong password showed a safe error; malformed email was rejected locally; Home/Profile remained usable in Airplane mode. |
| USR-004 | IMPLEMENTED — Credential Manager Google flow | P04-004 | Owner signed in with a dedicated disposable Google account; hosted provisioning succeeded. Canceling the chooser kept DriveVerse signed out. Missing-client-ID recovery remains unverified. |
| USR-005 | IMPLEMENTED — generic password-reset confirmation | P04-005 | Owner requested reset; app showed the generic confirmation and owner confirmed email delivery. Reset link was not opened; password unchanged. |
| USR-006 | IMPLEMENTED — UID-scoped local Room profile | P04-006, P04-013 | Synthetic “DriveVerse QA” display name persisted after restart. Under a separate disposable Google UID, neither that name nor the email test account’s contact appeared. Live profile/contact isolation verified; offline behavior remains open. |
| USR-007 | IMPLEMENTED — private profile-photo adapter and local cache | P04-007 | Deno suite passes 45/45; live authenticated upload returned 201 and restart display persisted. Hosted cache-miss download, replacement and deletion remain unverified. |
| USR-008 | IMPLEMENTED — local contacts, five-contact cap and validation | P04-008, P04-013 | Live UI blocked a sixth synthetic contact with “You can add up to five emergency contacts.” Owner confirmed all five test rows were removed. Live profile-cascade remains unverified; validator and Room cap/cascade tests passed earlier. |
| USR-009 | IMPLEMENTED — per-UID notification preferences and token lifecycle | P04-009, P04-014 | Email account’s all-off defaults and one-toggle restart/restore passed; a separate disposable Google UID also showed all eight defaults off. RTDB emulator ownership rules passed; live token registration/cleanup remain unverified. |
| USR-010 | IMPLEMENTED — private defaults; location sharing remains explicit per trip | P04-010, P04-013 | Owner confirmed both live switches start off; enabling then restoring only the future-sharing default saved locally and prompted no location permission. Both remain off. No location permission/tracking was enabled. |
| USR-011 | IMPLEMENTED — reauthenticated deletion saga with persisted retry phases | P04-011, P04-013 | Email/password disposable identity was deleted after explicit owner confirmation; app reported local profile-data removal. Unit retry/recovery and Auth Emulator deletion tests passed. Token cleanup was not independently inspected; disposable Google identity remains. |
| USR-012 | IMPLEMENTED — token cleanup attempt, token invalidation and Firebase sign-out | P04-012, P04-014 | Live email/Google sign-outs returned to signed-out state. RTDB ownership tests passed; live token record/invalidation and Google Credential Manager cleanup were not independently inspected. |

The test-source and execution states for these cases are recorded in [Phase 04 test cases](../testing/PHASE_04_TEST_CASES.md) and [test strategy](../testing/TEST_STRATEGY.md). Phase 04 is not complete until mandatory acceptance criteria and applicable local security/build checks pass; Google provider/device and live private-photo behavior may remain unverified without the required local configuration/device.

### Phase 04 verification record — 2026-12-11

- Android Gradle 9.4.1/JDK 21 verification passed `:app:assembleDebug`, `:app:assembleRelease`, `:app:testDebugUnitTest` (24/24), `:app:lintDebug`, and `:app:compileDebugAndroidTestKotlin`. The release output is unsigned. Instrumentation source compilation passed; no AVD or device was attached, so Room/Compose instrumentation was not executed.
- Firebase Auth and Realtime Database Emulator Suite passed 6/6 under `demo-driveverse` (one Auth integration case and five RTDB rules cases). The initial restricted localhost attempt timed out; the authorized local-only run succeeded. No real account or remote Firebase operation was used.
- The existing Deno Edge suite passed 30/30 and all four entrypoints type-check. Phase 04 added no Supabase API, PostgreSQL schema or Firebase rules; profile/preferences/contacts remain Room data.
- Debug and unsigned release APKs passed the privileged-credential marker scan; tracked secret/config filename checks, source/docs credential-pattern scan and `git diff --check` passed. No remote deployment or cloud mutation occurred.
- Google provider interaction, Android token/permission behavior, Room migration runtime and private profile-photo end-to-end behavior remain unverified because there is no emulator/device and no running local private-storage runtime in this verification.

### Phase 03 verification record — 2026-12-09

- `deno check` passed for all four Edge Function entrypoints. Fixed two strict TypeScript errors: the route limiter dependency now uses the actual scope union, and private-storage copies upload bytes into an `ArrayBuffer` accepted by `fetch` without changing the payload.
- Supabase Edge Function suite: `deno task test` passed 26/26. In addition to JWT, request bounds, private-file and allowlist coverage, handler-level tests verify per-user and aggregate daily/per-minute caps, fail-closed quota configuration, route-cache reuse/expiry, and sanitized upstream HTTP 429 handling.
- Docker CLI and engine were available as version 29.10.1 when the installed Docker Desktop `resources\bin` directory was added to the process PATH. Supabase CLI 3.5.0 started the local stack; all ten Supabase containers reported `Up`. The local stack was not reset and no volume was deleted.
- `supabase test db` exited successfully against the local database; `supabase/tests/security.sql` declares and passes 13 pgTAP assertions. A zero-row local PostgREST request to `api_rate_limit_events` returned HTTP 200. Local platform status supplied `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, and `SUPABASE_ANON_KEY` to the local stack; values were not added to files.
- `supabase functions serve --env-file supabase/functions/.env` served all four existing Edge Functions locally. Unauthenticated requests to all four returned HTTP 401. The local env file has the ORS key, bounded daily caps, project/database identifiers and one development UID, but `FIREBASE_SERVICE_ACCOUNT_JSON` is an empty JSON object and is not a usable credential.
- Firebase Auth/RTDB emulator rules passed 5/5 against `demo-driveverse`, covering unauthenticated denial, own-token CRUD, cross-user denial, malformed/stale/extra fields, and locked trip paths. Firebase Emulator Suite isolation was explicit in CLI output.
- Android Firebase project ID, project number and RTDB URL matched the target in local properties/root environment; Google Services JSON matched the Firebase project and registered `com.driveverse.app`. Supabase URL/ref/publishable key and map-style URL matched the local Android configuration. Values were not printed. Android debug assembly, 12/12 unit tests, and lint passed from a writable staged checkout using Gradle 9.4.1 and JDK 21. OneDrive denied build-output writes in the repository itself. The staged debug APK scan found no ORS key, service-account field/private-key marker, or Supabase service-role credential; generated BuildConfig had no server-secret fields and used `demo-driveverse`. No device/AVD was available for instrumentation or FCM delivery.
- `FIREBASE_DEV_UIDS` contains one syntactically valid development UID locally. Deno tests verify allowlist/self-only behavior, and the local notification endpoint denies unauthenticated calls. No FCM message was sent because no valid service-account credential or intended development device/token was available.
- IAM identity, the three required effective permissions, and direct/inherited grants remain unverified: the configured service-account JSON lacks `type`, target project ID, client email and private key. No IAM binding was changed. The Edge env file was loaded for local serving, but Firebase service-account operations cannot succeed until the valid dedicated credential is installed there.
- Outbound DNS failed for current Firebase Auth/RTDB and hosted Supabase PostgREST probes; Firebase CLI reauthentication also could not refresh its expired local user session. Firebase Spark and Supabase Free were confirmed read-only in the earlier same-day check, but plan status could not be refreshed in this run. No remote rules, SQL, bucket, function, secret, or notification was deployed or changed.
- Git ignore checks passed for `.env`, `supabase/functions/.env`, `android/local.properties`, `android/app/google-services.json`, build outputs and service-account paths; no sensitive-name file is tracked. Android source contains no server-only secret references, and ORS key access is confined to the Edge route provider. A raw local Supabase CLI status response can include generated localhost credentials; do not capture or paste that output.
- One CLI diagnostic response displayed generated local-only Supabase credentials in the tool transcript. They point to the local `127.0.0.1` stack; no hosted project credential was queried, written to repository files, included in Git or packaged in Android. No remote plan, billing, deployment or role change occurred.

### FCM verification attempt — 2026-12-09

- Google Services JSON identifies Firebase project `driveverse-2bc26` and contains the `com.driveverse.app` registration. The debug configuration currently enables the Firebase emulator and disables live Firebase; `.firebaserc` selects `demo-driveverse` for emulator use.
- ADB is installed, but `adb devices -l` could not enumerate devices because its server failed to start on port 5037 and alternate port 5039. Device connection/authorization and Android notification permissions are therefore unknown.
- A prior debug APK is present, but a fresh `:app:assembleDebug :app:testDebugUnitTest` could not start: the Gradle 9.4.1 distribution was not cached in the writable Gradle home and `services.gradle.org` failed DNS resolution. No fresh APK was installed.
- `FIREBASE_SERVICE_ACCOUNT_JSON` in the Edge Function environment is not a usable service-account credential. Its principal identity, required effective permissions (`firebaseauth.users.get`, `firebaseauth.users.update`, `cloudmessaging.messages.create`) and direct/inherited IAM grants remain unverified; no IAM was changed.
- Root `.env` and `supabase/functions/.env` each contain one syntactically valid development UID, but the two allowlists do not match. There is no authenticated device user to compare with the function's allowlist.
- FCM token registration and foreground/background delivery are implemented in source but were not device-verified. No device token was retrieved or printed. The local test sender currently sends category `MILESTONE`; Android renders “Trip milestone” and a generic body, not the requested test title/body.
- `deno task test` passed 26/26, including Firebase token validation, allowlist/self-scope checks and rule-checked lookup of only the caller's Android device tokens. This run did not make an unauthenticated HTTP request to a running Edge Function: Supabase CLI is unavailable and Docker API access was denied. The source handler authenticates before checking the UID allowlist; live runtime denial was not re-verified.
- No FCM HTTP v1 `validate_only` request or notification send occurred. The local Supabase stack did not start, the debug app was not installed, and the intended authenticated UID, token, notification permission and foreground/background receipt were not verified. Notification delivery is **NOT VERIFIED**.
- Firebase Spark and Supabase Free were not refreshed during this attempt. No billing, remote deployment, IAM change or Phase 04 work occurred.

### FCM validation-only contract fix — 2026-12-11

- Source review found that the old `test-notification` handler returned HTTP 400 for every non-empty JSON object after authentication. It did not expose a validation-only mode. FCM upstream failures were swallowed and returned as HTTP 503, so a 400 from that handler was a request-contract rejection, not an FCM invalid-token result. The exact live device request body was not captured, so this source-level diagnosis is consistent with the reported symptom but is not a reproduced live request.
- Added an exact `{"validate_only":true}` request mode while preserving `{}` for the existing test send. The server still reads the target token(s) only from the authenticated UID's RTDB path. Client token, UID, device-key, message, and recipient fields remain rejected. Validation sends the FCM HTTP v1 `validate_only: true` flag and returns no message to the device; see the [Firebase send method](https://firebase.google.com/docs/reference/fcm/rest/v1/projects.messages.send).
- Added sanitized FCM diagnostics containing the HTTP/API code, status, safe message, recognized detail type, FCM-specific code, and field paths. Registration tokens, bearer values, PEM blocks, and long token-like strings are redacted. Android's Edge Function adapter now constructs only `{"validate_only":true}` for registration validation.
- `deno task test` passed 30/30; `deno check` passed for all four Edge Function entrypoints; `deno fmt --check` passed for the changed Edge Function files. The added Android unit test and app build could not run: Gradle 9.4.1 is not cached, and `services.gradle.org` failed DNS resolution from a workspace-local Gradle home.
- Initial local Docker inspection showed the Supabase Edge runtime and local stack containers running. Its six inspected log lines included one test-notification mention, no HTTP 400/`invalid_request` line, and no FCM diagnostic; the reported failure was not reproduced in local logs. After the requested runtime restart, the Edge runtime no longer appeared in `docker ps -a`; the other local Supabase containers remained up and the function endpoint was unreachable. Supabase CLI is unavailable, so the function runtime could not be recreated through the project's normal local workflow.
- `adb devices -l` failed because the ADB daemon could not start on port 5037. The device's authenticated UID, current SDK token, notification permission, and receipt state could not be checked. In this checkout, `firebase.useEmulators` and `firebase.useLive` are unset; the debug build therefore defaults to `demo-driveverse` and keeps live Firebase off. No FCM verification UI/harness is present in the checked-in Android source; the client adapter exposes the new validation request only. No OAuth token exchange, FCM validation request, foreground/background notification, remote deployment, RTDB rule change, IAM change, billing change, or cloud data mutation occurred. FCM validation and delivery remain **NOT VERIFIED**; Android device access, local Edge runtime, and a working Gradle distribution are the remaining verification blockers.

### Phase 02 verification record — 2026-12-06

- Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk` (`com.driveverse.app`).
- Five Android unit tests passed; lint passed with seven advisory warnings (newer tool/dependency versions and target SDK 36); instrumentation test sources compiled.
- No Android emulator or physical device was available, so instrumentation tests and on-device visual review remain outstanding.
- Cloud projects, credentials, Firebase rules, Supabase schema/functions/storage, and business features remain unconfigured and unimplemented.
- Local toolchain: Gradle 9.4.1, Android Gradle Plugin 9.2.0, compile SDK 37, target SDK 36, min SDK 26.

Allowed statuses: NOT STARTED, IN PROGRESS, IMPLEMENTED, TESTED, VERIFIED, BLOCKED, COMPLETE. Evidence is required before moving beyond NOT STARTED; phase-level COMPLETE status is recorded by the project owner.

| Feature ID | Module | Feature | Phase | Status |
|---|---|---|---:|---|
| USR-001 | User Management | Splash screen and onboarding | 4 | COMPLETE |
| USR-002 | User Management | User registration and login | 4 | COMPLETE |
| USR-003 | User Management | Email/password authentication | 4 | COMPLETE |
| USR-004 | User Management | Google Sign-In | 4 | COMPLETE |
| USR-005 | User Management | Password reset | 4 | COMPLETE |
| USR-006 | User Management | User profile management | 4 | COMPLETE |
| USR-007 | User Management | Profile photo | 4 | COMPLETE |
| USR-008 | User Management | Emergency contacts | 4 | COMPLETE |
| USR-009 | User Management | Notification preferences | 4 | COMPLETE |
| USR-010 | User Management | Privacy settings | 4 | COMPLETE |
| USR-011 | User Management | Account deletion | 4 | COMPLETE |
| USR-012 | User Management | Logout | 4 | COMPLETE |
| VEH-001 | Vehicle Management | Add and manage multiple vehicles | 5 | VERIFIED |
| VEH-002 | Vehicle Management | Car and motorcycle profiles | 5 | VERIFIED |
| VEH-003 | Vehicle Management | Vehicle specifications | 5 | VERIFIED |
| VEH-004 | Vehicle Management | Registration and insurance details | 5 | VERIFIED |
| VEH-005 | Vehicle Management | Vehicle document vault | 5 | VERIFIED |
| VEH-006 | Vehicle Management | Fuel logs | 5 | VERIFIED |
| VEH-007 | Vehicle Management | Mileage calculations | 5 | VERIFIED |
| VEH-008 | Vehicle Management | Odometer tracking | 5 | VERIFIED |
| VEH-009 | Vehicle Management | Service and maintenance records | 5 | PASS |
| VEH-010 | Vehicle Management | Service reminders | 5 | PASS |
| VEH-011 | Vehicle Management | Insurance renewal reminders | 5 | PASS |
| VEH-012 | Vehicle Management | PUC expiry reminders | 5 | PASS |
| VEH-013 | Vehicle Management | Maintenance expenses | 5 | PASS |
| VEH-014 | Vehicle Management | Vehicle history and statistics | 5 | PASS |
| TRP-001 | Trip Planning | Solo and group trips | 6 | NOT STARTED |
| TRP-002 | Trip Planning | Source and destination | 6 | NOT STARTED |
| TRP-003 | Trip Planning | Multiple waypoints | 6 | NOT STARTED |
| TRP-004 | Trip Planning | Route planning | 6 | NOT STARTED |
| TRP-005 | Trip Planning | Distance and estimated arrival time | 6 | NOT STARTED |
| TRP-006 | Trip Planning | Trip itinerary | 6 | NOT STARTED |
| TRP-007 | Trip Planning | Planned departure time | 6 | NOT STARTED |
| TRP-008 | Trip Planning | Estimated fuel consumption | 6 | NOT STARTED |
| TRP-009 | Trip Planning | Estimated fuel cost | 6 | NOT STARTED |
| TRP-010 | Trip Planning | Trip budget | 6 | NOT STARTED |
| TRP-011 | Trip Planning | Trip checklist | 6 | NOT STARTED |
| TRP-012 | Trip Planning | Saved trips | 6 | NOT STARTED |
| TRP-013 | Trip Planning | Trip history | 6 | NOT STARTED |
| TRP-014 | Trip Planning | Trip duplication | 6 | NOT STARTED |
| CNV-001 | Convoy Management | Create private convoys | 7 | NOT STARTED |
| CNV-002 | Convoy Management | Join using invitation codes | 7 | NOT STARTED |
| CNV-003 | Convoy Management | Join using QR codes | 7 | NOT STARTED |
| CNV-004 | Convoy Management | Trip leader assignment | 7 | NOT STARTED |
| CNV-005 | Convoy Management | Leader transfer | 7 | NOT STARTED |
| CNV-006 | Convoy Management | Member management | 7 | NOT STARTED |
| CNV-007 | Convoy Management | Vehicle assignment | 7 | NOT STARTED |
| CNV-008 | Convoy Management | Convoy member readiness | 7 | NOT STARTED |
| CNV-009 | Convoy Management | Start, pause, resume and complete trip | 7 | NOT STARTED |
| CNV-010 | Convoy Management | Remove or leave convoy | 7 | NOT STARTED |
| CNV-011 | Convoy Management | Convoy status dashboard | 7 | NOT STARTED |
| CNV-012 | Convoy Management | Arrival confirmation | 7 | NOT STARTED |
| CNV-013 | Convoy Management | Convoy activity history | 7 | NOT STARTED |
| GPS-001 | Live GPS Tracking | Real-time vehicle map | 8 | NOT STARTED |
| GPS-002 | Live GPS Tracking | Current vehicle location | 8 | NOT STARTED |
| GPS-003 | Live GPS Tracking | Vehicle speed | 8 | NOT STARTED |
| GPS-004 | Live GPS Tracking | Travel direction | 8 | NOT STARTED |
| GPS-005 | Live GPS Tracking | Distance between vehicles | 8 | NOT STARTED |
| GPS-006 | Live GPS Tracking | Distance travelled | 8 | NOT STARTED |
| GPS-007 | Live GPS Tracking | Distance remaining | 8 | NOT STARTED |
| GPS-008 | Live GPS Tracking | Individual vehicle ETA | 8 | NOT STARTED |
| GPS-009 | Live GPS Tracking | Last known location | 8 | NOT STARTED |
| GPS-010 | Live GPS Tracking | Location timestamps | 8 | NOT STARTED |
| GPS-011 | Live GPS Tracking | Vehicle online/offline status | 8 | NOT STARTED |
| GPS-012 | Live GPS Tracking | Route deviation alerts | 8 | NOT STARTED |
| GPS-013 | Live GPS Tracking | Vehicle separation alerts | 8 | NOT STARTED |
| GPS-014 | Live GPS Tracking | Configurable separation thresholds | 8 | NOT STARTED |
| GPS-015 | Live GPS Tracking | Automatic reconnection | 8 | NOT STARTED |
| GPS-016 | Live GPS Tracking | Adaptive location update frequency | 8 | NOT STARTED |
| GPS-017 | Live GPS Tracking | Location sharing controls | 8 | NOT STARTED |
| GPS-018 | Live GPS Tracking | Background tracking during active trips | 8 | NOT STARTED |
| GPS-019 | Live GPS Tracking | Battery optimization | 8 | NOT STARTED |
| MLS-001 | Milestone Management | Leader-configured milestones | 9 | NOT STARTED |
| MLS-002 | Milestone Management | Distance-based milestones | 9 | NOT STARTED |
| MLS-003 | Milestone Management | Location-based milestones | 9 | NOT STARTED |
| MLS-004 | Milestone Management | Custom milestones | 9 | NOT STARTED |
| MLS-005 | Milestone Management | Automatic completion detection | 9 | NOT STARTED |
| MLS-006 | Milestone Management | Individual vehicle progress | 9 | NOT STARTED |
| MLS-007 | Milestone Management | Group milestone progress | 9 | NOT STARTED |
| MLS-008 | Milestone Management | Milestone completion notifications | 9 | NOT STARTED |
| MLS-009 | Milestone Management | Milestone celebration animations | 9 | NOT STARTED |
| MLS-010 | Milestone Management | Achievement badges | 9 | NOT STARTED |
| MLS-011 | Milestone Management | Milestone history | 9 | NOT STARTED |
| PIT-001 | Smart Pit Stop Management | Leader-configured pit stop intervals | 9 | NOT STARTED |
| PIT-002 | Smart Pit Stop Management | Distance-based break reminders | 9 | NOT STARTED |
| PIT-003 | Smart Pit Stop Management | Time-based break reminders | 9 | NOT STARTED |
| PIT-004 | Smart Pit Stop Management | Nearby petrol pumps | 9 | NOT STARTED |
| PIT-005 | Smart Pit Stop Management | EV charging stations | 9 | NOT STARTED |
| PIT-006 | Smart Pit Stop Management | Restaurants and cafés | 9 | NOT STARTED |
| PIT-007 | Smart Pit Stop Management | Restrooms | 9 | NOT STARTED |
| PIT-008 | Smart Pit Stop Management | Hotels | 9 | NOT STARTED |
| PIT-009 | Smart Pit Stop Management | Nearby mechanics | 9 | NOT STARTED |
| PIT-010 | Smart Pit Stop Management | Nearby hospitals | 9 | NOT STARTED |
| PIT-011 | Smart Pit Stop Management | Pit stop suggestions along the route | 9 | NOT STARTED |
| PIT-012 | Smart Pit Stop Management | Manual pit stop selection | 9 | NOT STARTED |
| PIT-013 | Smart Pit Stop Management | Leader-approved pit stops | 9 | NOT STARTED |
| PIT-014 | Smart Pit Stop Management | Pit stop notifications | 9 | NOT STARTED |
| PIT-015 | Smart Pit Stop Management | Arrival and departure confirmation | 9 | NOT STARTED |
| PIT-016 | Smart Pit Stop Management | Pit stop history | 9 | NOT STARTED |
| COM-001 | Convoy Communication | Real-time group chat | 10 | NOT STARTED |
| COM-002 | Convoy Communication | Live push-to-talk walkie-talkie | 10 | NOT STARTED |
| COM-003 | Convoy Communication | Single-speaker control | 10 | NOT STARTED |
| COM-004 | Convoy Communication | Push-to-talk session management | 10 | NOT STARTED |
| COM-005 | Convoy Communication | Speaker identification | 10 | NOT STARTED |
| COM-006 | Convoy Communication | Connection status | 10 | NOT STARTED |
| COM-007 | Convoy Communication | Recorded voice messages | 10 | NOT STARTED |
| COM-008 | Convoy Communication | Leader broadcasts | 10 | NOT STARTED |
| COM-009 | Convoy Communication | Quick predefined messages | 10 | NOT STARTED |
| COM-010 | Convoy Communication | Stop and wait requests | 10 | NOT STARTED |
| COM-011 | Convoy Communication | Ready-to-depart messages | 10 | NOT STARTED |
| COM-012 | Convoy Communication | Message timestamps | 10 | NOT STARTED |
| COM-013 | Convoy Communication | Message delivery acknowledgement | 10 | NOT STARTED |
| COM-014 | Convoy Communication | Unread message indicators | 10 | NOT STARTED |
| COM-015 | Convoy Communication | Notification preferences | 10 | NOT STARTED |
| SOS-001 | Safety and Emergency Assistance | SOS button | 11 | NOT STARTED |
| SOS-002 | Safety and Emergency Assistance | Emergency location sharing | 11 | NOT STARTED |
| SOS-003 | Safety and Emergency Assistance | Emergency contact calling | 11 | NOT STARTED |
| SOS-004 | Safety and Emergency Assistance | Vehicle breakdown alerts | 11 | NOT STARTED |
| SOS-005 | Safety and Emergency Assistance | Lost convoy alerts | 11 | NOT STARTED |
| SOS-006 | Safety and Emergency Assistance | Nearby hospital discovery | 11 | NOT STARTED |
| SOS-007 | Safety and Emergency Assistance | Nearby mechanic discovery | 11 | NOT STARTED |
| SOS-008 | Safety and Emergency Assistance | Emergency event notifications | 11 | NOT STARTED |
| SOS-009 | Safety and Emergency Assistance | Emergency acknowledgement | 11 | NOT STARTED |
| SOS-010 | Safety and Emergency Assistance | Emergency event resolution | 11 | NOT STARTED |
| SOS-011 | Safety and Emergency Assistance | Emergency history | 11 | NOT STARTED |
| SOS-012 | Safety and Emergency Assistance | Notification delivery status | 11 | NOT STARTED |
| SOS-013 | Safety and Emergency Assistance | Driver distraction prevention | 11 | NOT STARTED |
| EXP-001 | Expense Management | Individual expenses | 12 | NOT STARTED |
| EXP-002 | Expense Management | Shared group expenses | 12 | NOT STARTED |
| EXP-003 | Expense Management | Fuel costs | 12 | NOT STARTED |
| EXP-004 | Expense Management | Toll costs | 12 | NOT STARTED |
| EXP-005 | Expense Management | Food expenses | 12 | NOT STARTED |
| EXP-006 | Expense Management | Accommodation expenses | 12 | NOT STARTED |
| EXP-007 | Expense Management | Parking expenses | 12 | NOT STARTED |
| EXP-008 | Expense Management | Custom expense categories | 12 | NOT STARTED |
| EXP-009 | Expense Management | Equal expense splitting | 12 | NOT STARTED |
| EXP-010 | Expense Management | Custom expense splitting | 12 | NOT STARTED |
| EXP-011 | Expense Management | Outstanding balances | 12 | NOT STARTED |
| EXP-012 | Expense Management | Member settlements | 12 | NOT STARTED |
| EXP-013 | Expense Management | Trip budget monitoring | 12 | NOT STARTED |
| EXP-014 | Expense Management | Expense statistics | 12 | NOT STARTED |
| EXP-015 | Expense Management | Exportable expense reports | 12 | NOT STARTED |
| MEM-001 | Trip Memories | Trip photo gallery | 13 | NOT STARTED |
| MEM-002 | Trip Memories | Location-tagged photographs | 13 | NOT STARTED |
| MEM-003 | Trip Memories | Travel journal | 13 | NOT STARTED |
| MEM-004 | Trip Memories | Visited locations | 13 | NOT STARTED |
| MEM-005 | Trip Memories | Trip timeline | 13 | NOT STARTED |
| MEM-006 | Trip Memories | Trip statistics | 13 | NOT STARTED |
| MEM-007 | Trip Memories | Trip completion summary | 13 | NOT STARTED |
| MEM-008 | Trip Memories | Shareable trip reports | 13 | NOT STARTED |
| MEM-009 | Trip Memories | Local photo storage | 13 | NOT STARTED |
| MEM-010 | Trip Memories | Limited cloud photo backups | 13 | NOT STARTED |
| MEM-011 | Trip Memories | Cloud document backups | 13 | NOT STARTED |
| MEM-012 | Trip Memories | Backup restoration | 13 | NOT STARTED |
| GAM-001 | Gamification | Distance achievement badges | 14 | NOT STARTED |
| GAM-002 | Gamification | Milestone badges | 14 | NOT STARTED |
| GAM-003 | Gamification | Completed trip badges | 14 | NOT STARTED |
| GAM-004 | Gamification | Convoy completion rewards | 14 | NOT STARTED |
| GAM-005 | Gamification | Travel achievement collection | 14 | NOT STARTED |
| GAM-006 | Gamification | Personal travel statistics | 14 | NOT STARTED |
| GAM-007 | Gamification | Total distance travelled | 14 | NOT STARTED |
| GAM-008 | Gamification | Total completed trips | 14 | NOT STARTED |
| GAM-009 | Gamification | Achievement history | 14 | NOT STARTED |
| GAM-010 | Gamification | Celebration animations | 14 | NOT STARTED |
| OFF-001 | Offline Support and Synchronization | Offline trip information | 15 | NOT STARTED |
| OFF-002 | Offline Support and Synchronization | Last known vehicle locations | 15 | NOT STARTED |
| OFF-003 | Offline Support and Synchronization | Offline expense management | 15 | NOT STARTED |
| OFF-004 | Offline Support and Synchronization | Offline vehicle management | 15 | NOT STARTED |
| OFF-005 | Offline Support and Synchronization | Offline travel journal | 15 | NOT STARTED |
| OFF-006 | Offline Support and Synchronization | Local data persistence | 15 | NOT STARTED |
| OFF-007 | Offline Support and Synchronization | Pending synchronization queue | 15 | NOT STARTED |
| OFF-008 | Offline Support and Synchronization | Automatic background synchronization where supported | 15 | NOT STARTED |
| OFF-009 | Offline Support and Synchronization | Retry mechanisms | 15 | NOT STARTED |
| OFF-010 | Offline Support and Synchronization | Conflict resolution | 15 | NOT STARTED |
| OFF-011 | Offline Support and Synchronization | Duplicate prevention | 15 | NOT STARTED |
| OFF-012 | Offline Support and Synchronization | Network connectivity indicators | 15 | NOT STARTED |
| OFF-013 | Offline Support and Synchronization | Graceful degradation when cloud services are unavailable | 15 | NOT STARTED |

### Historical hosted integration review — earlier 2026-12-12 (superseded by the final preflight above)

- Read-only Supabase checks verified project `ncxjwirolzxdegvbywxv` as active and healthy on the Free plan, in `ap-southeast-1`, PostgreSQL 17.12. Remote migration history is empty; there are no deployed Edge Functions or application tables. Five existing buckets are private and empty. No hosted change was made.
- The Supabase Dashboard shows the Firebase third-party Auth integration enabled for Firebase project `driveverse-2bc26`. Hosted Function secret presence is not available through the connected read-only tools. Three security warnings remain: `public.rls_auto_enable()` is `SECURITY DEFINER` and executable by `anon` and `authenticated`, and Supabase Auth leaked-password protection is disabled. The function is owned by `postgres`, has `search_path=pg_catalog`, and is attached to the `ensure_rls` DDL event trigger; no migration in this repository creates it. Its exact creator is unknown. Recommended follow-up is to revoke client EXECUTE grants after a local event-trigger regression check; no change was made. Leaked-password protection is outside the current Firebase-only password flow.
- The debug APK was inspected directly at `android/app/build/outputs/apk/debug/app-debug.apk`. Its compiled BuildConfig uses live Firebase project `driveverse-2bc26`, `FIREBASE_USE_EMULATORS=false`, and Supabase ref `ncxjwirolzxdegvbywxv`. A marker scan found no service-account/private-key, ORS-secret environment name, or Supabase service-role environment marker. The APK is a local artifact; ADB found no connected device, so the installed app state and runtime sign-in were not checked. Firebase Console confirms Spark and Email/Password and Google providers enabled. The Android package/debug certificate and Android/web OAuth clients match the project configuration.
- The ignored local service-account JSON is structurally complete and targets `driveverse-2bc26`. A non-disclosing OAuth exchange succeeded. Google Cloud IAM `testIamPermissions` confirmed `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create`; the project IAM page shows the dedicated “Limited Access” role. No IAM grant was changed. These checks validate the local credential, not the separately stored hosted secret value.
- Shared Edge Function validation checks Firebase JWT signature, project, time claims, UID, account existence, disabled state and revocation; lookup failures fail closed. The Identity Toolkit OAuth token is cached in memory for four minutes per function isolate, but account state is checked every request. Deno tests pass 38/38, all four entrypoints pass `deno check`, and changed TypeScript passes `deno fmt --check`. Focused Firebase JWT/account tests passed 16/16. Firebase Emulator Auth/RTDB tests passed 6/6; the CLI wrapper reported a shutdown/config-store error after the test results. No device is connected, so live Google sign-in, notification behavior and installed-app runtime remain unverified.
- The revised local pgTAP suite passed 13/13. The pinned Supabase CLI 3.5.0 hosted dry-run targeted `ncxjwirolzxdegvbywxv` and reported `20261208000000_driveverse_private_storage_and_rate_limits.sql` pending without pushing it. That migration combines the Phase 04 profile-photo bucket with rate-limit scopes for directions, geocoding, places and test notifications; do not apply it under the current Phase 05 exclusion. Four other hosted buckets remain untouched.
- Hosted Functions Secrets lists the Firebase project ID, database URL, service-account JSON and development UID variables, plus ORS values. Supabase does not expose saved values, and no Edge Functions are deployed; the hosted secret contents and authenticated runtime remain unverified. Source has no ORS per-minute environment variables; per-minute limits are code-configured.
- **Deployment recommendation: NO-GO.** Three Security Advisor warnings remain; hosted secret values/runtime are not verified; no hosted Firebase-token test can run with zero deployed functions; and the pending migration mixes Phase 04 with Phase 05-related rate-limit scopes. No migration, bucket, function, secret, IAM grant, Firebase provider, billing setting, or notification was changed remotely. Phase 04 remains IN PROGRESS.
