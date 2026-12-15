# Cloud Configuration and Deployment Gate

## Phase 04 final acceptance closure — 2026-12-14

- The project owner reports a manual live Firebase Realtime Database verification for Account A: the original device registration existed before sign-out, the exact old registration was absent after sign-out, Account A signed in again successfully, a new registration appeared with a different key, and the old registration remained absent. This was the expected per-user device-token data lifecycle; no registration key, token, UID or credential was provided or recorded here.
- This manual observation closes the live FCM registration cleanup evidence for USR-009 and USR-012. The separate `FirebaseSignOutRegistrationAcceptanceTest` instrumentation harness was built but **not executed** and is not represented as passing.
- No Firebase configuration, RTDB rules, Supabase resource, secret, IAM permission, billing setting or cloud deployment changed during this manual verification. Phase 04 is COMPLETE for USR-001–USR-012. Firebase remains Spark and Supabase remains Free; Phase 05 M0 is approved and M1 is authorized for VEH-001–VEH-004 only. Phase 05 remains IN PROGRESS with M1 verified locally on 2026-12-15; no Phase 05 cloud changes are authorized.

## Corrective function deployment and runtime evidence — 2026-12-14

- Target was explicitly `ncxjwirolzxdegvbywxv` (Firebase `driveverse-2bc26` remains Spark; Supabase remains Free). After the owner's explicit authorization, Supabase CLI 3.5.0 deployed only `provision-firebase-role` v3→v4 and `private-storage` v1→v2. Both are ACTIVE and preserve gateway `verify_jwt=false`. No database migration, secret, IAM, provider, bucket-policy, billing, or APK change was made.
- The shared Firebase account-state correction follows Firebase Admin optional-field semantics: omitted `disabled` is treated as enabled and omitted `validSince` means no revocation boundary; malformed present fields, explicitly disabled accounts, missing accounts, UID mismatch, and sessions strictly older than a valid boundary remain rejected. Equality at the boundary remains accepted. Firebase ID-token signature, issuer, audience, temporal, and UID checks were not relaxed. Private-storage ownership validation remains mandatory.
- Fresh local checks: Deno tests 45/45; both Phase 04 Edge Function type-checks pass; `git diff --check` passes. Read-only post-deploy listing confirmed both functions ACTIVE with `verify_jwt=false`. Missing-Authorization and fixed malformed-Bearer requests returned HTTP 401 for each function. A read-only catalog check confirmed `profile-photos.public=false`.
- Live evidence: after owner sign-out/sign-in on `SM-S918B`, `provision-firebase-role` returned HTTP 200 and the app reported successful sign-in. The subsequent authenticated role claim was observed only as `authenticated`; no token, UID, subject or email was read. The owner-selected disposable image upload returned HTTP 201 and the app reported “Profile photo saved.” Aggregate-only database evidence found one object under the owner-scoped `profile_photo/` prefix (count 1). After owner replacement with a second disposable image, the app again reported success and the count remained 1. New uploads use unique random object names, so the unchanged count supports cleanup of the previous object. No object key was retrieved.
- The owner closed/reopened DriveVerse from Recents and confirmed the photo still displays (local restart persistence). Then normal sign-out cleared the local photo cache; after fresh sign-in the photo loaded again. Sanitized aggregate logs showed one authenticated `private-storage` GET returning 200 and one signed-object request returning 200, without reading the URL or object path. The owner tapped “Remove photo”; the app reported removal, the hosted owner-prefix count fell to 0, and after restart the photo remained absent. The initial owner-photo lifecycle passed; the later A/B cross-user denial and cellular-only lifecycle are recorded in the targeted acceptance follow-up below. No app data was cleared; the phone was disconnected from USB for mobile-data testing.
- After a separate explicit confirmation, the owner reauthenticated and permanently deleted the disposable email/password Firebase identity; DriveVerse reported “Account deleted, and this device’s profile data removed.” The profile-photo bucket was already empty and the synthetic contacts had been removed. No identity, email or UID was inspected as part of this evidence. The separate disposable Google Firebase identity remains and was not authorized for deletion.
- Quota impact was not freshly remeasured for this targeted function deployment. The previously reviewed Firebase Spark and Supabase Free meters were within limits; the deployment used the two existing functions and a small number of requests. One disposable profile image was uploaded, replaced, then removed; current aggregate object count is 0. No plan change or paid resource was introduced. At that deployment checkpoint Phase 04 remained IN PROGRESS; the later manual acceptance closure is recorded above.

Deployment commands executed, in order:

```powershell
npx --yes supabase@3.5.0 functions deploy provision-firebase-role --remote=ncxjwirolzxdegvbywxv --use-api --no-verify-jwt --yes
npx --yes supabase@3.5.0 functions deploy private-storage --remote=ncxjwirolzxdegvbywxv --use-api --no-verify-jwt --yes
```

`--no-verify-jwt` preserves Firebase-token compatibility at the Supabase gateway; each deployed handler continues to enforce Firebase authentication and account/ownership checks.

## Targeted acceptance follow-up — 2026-12-14 (checkpoint before final manual RTDB verification)

- The hosted A/B test used the existing private-storage authorization contract and two disposable Firebase identities. Account A uploaded and read its own photo. Account B received denial for A's object on GET and DELETE; a POST carrying A's key could not overwrite that key and instead created an object scoped to B. Both users could read permitted owner-scoped objects. Missing and malformed Firebase authorization continued to return HTTP 401. No bucket policy, RLS, function, secret, migration, IAM, or billing setting changed.
- With USB disconnected, Wi-Fi disabled, and cellular data enabled on SM-S918B, Account A signed in and opened Profile. The app saved a disposable photo; after sign-out/sign-in, the photo loaded from hosted storage; removal persisted. Sanitized aggregate logs for the bounded test window showed six provision-firebase-role HTTP 200 responses, one private-storage HTTP 201 response, and two private-storage HTTP 200 responses. The query returned function labels, status codes, and counts only; it did not select request identities, paths, URLs, or tokens.
- After photo removal, a read-only SQL aggregate returned zero rows in the profile-photos bucket. No test image or path remained. No Docker service, ADB reverse, local emulator, or local Edge Function was needed for the cellular flow.
- Live RTDB instrumentation found the active device registration beneath the signed-in UID path, denied root and other-UID reads, preserved other device keys across the sign-out/sign-in cycle, restored the active registration, and removed its synthetic sibling entry. The test runner does not report whether the FCM token key rotated, so the exact prior-key deletion remains unconfirmed.
- The isolated missing-Google-client-ID test returned a safe unavailable result before Credential UI. No invalid-but-present client ID was tested. Current notification preferences and Android notification permission were restored off; no notification was sent and no location permission was enabled.
- Final blocker follow-up: Google failure handling passed 3/3 unit tests and 3/3 SM-S918B instrumentation tests; the unrecognized-client provider exception was synthetic and no real Google provider dialog was opened. Account-deletion recovery passed 10/10, including Firebase success followed by a failed Room completion marker and restart recovery from its durable confirmation receipt. The exact FCM sign-out harness compiled, but ADB could not bind its normal port 5037; the alternate 5038 server enumerated no device. The owner reports Account A signed in and registration active; no sign-out was attempted, and exact old-key removal remains unverified.
- For the Account A lifecycle check, the owner enabled only Trip announcements and Android notification permission. No notification was sent. Restore the preference and permission to off as test-state cleanup.
- Firebase remains Spark and Supabase remains Free. This follow-up created no cloud resources or charges; the object count is zero. At the time of that follow-up, Phase 04 remained IN PROGRESS; the owner's later manual live RTDB verification closes the FCM acceptance gap as recorded above.
## Final acceptance read-only refresh — 2026-12-13

- **Project/plan identity and Firebase providers:** Firebase `driveverse-2bc26` remains Spark; Supabase `ncxjwirolzxdegvbywxv` is `ACTIVE_HEALTHY` on Free. Firebase Email/Password and Google providers are enabled. The owner completed disposable email/password sign-in on the phone; Google account-selection/Credential Manager runtime flow remains unverified. On 2026-12-14 only `provision-firebase-role` was redeployed for safe failure-stage diagnostics; no billing, IAM, Auth-provider, migration, bucket or secret change was made. Firebase OAuth/effective IAM was previously verified and was not repeated.
- **Security Advisor:** after refresh and rerun, the two `rls_auto_enable()` client-EXECUTE findings are absent. One warning remains: leaked-password protection is disabled. Supabase native Email is disabled and Firebase third-party Auth is enabled; the app uses Firebase Auth, so that finding is not applicable to the current DriveVerse login route, but it remains a dashboard warning. Advisor also showed an informational RLS-enabled/no-policy finding for the rate-limit ledger and an unused-index performance note. Read-only SQL confirms the helper remains owned by `postgres`, `SECURITY DEFINER` with `search_path=pg_catalog`, ACL only for its owner; `ensure_rls` remains enabled and still invokes the helper. The rate-limit ledger has RLS and no direct client/service-role table grants; the service-role RPC permission remains intact. No remediation was needed or applied.
- **Hosted function authentication:** only `private-storage` and `provision-firebase-role` are deployed. Both retain gateway `verify_jwt=false` for Firebase-token compatibility and mandatory handler-level Firebase signature/project/time/UID, account-existence/disabled/revocation and ownership checks. `provision-firebase-role` is active at version 3 (deployed 2026-12-14 06:59:33 UTC). The no-Bearer probe returned the unchanged generic HTTP 401. The post-v3 Android request returned HTTP 401 at 2026-12-14 07:00:42.629 UTC, followed by fixed stage `firebase_account_state_invalid` at .642 UTC. The `localId` comparison and explicit disabled-user branch passed; `disabled` was neither `true` nor boolean `false`. The function rejected this before revocation checks and custom-claim provisioning. The raw account response was not retrieved, so the diagnostic cannot distinguish omitted `disabled` from a malformed present value. Firebase Admin Node treats omitted `disabled` as enabled and accepts check-revoked verification when `validSince` is absent (no revocation boundary); its valid-account fixture omits both fields. When `validSince` is present, it is a seconds-since-epoch string and marks the boundary before which tokens are revoked. The Admin SDK accepts `auth_time` equal to that boundary, so only a strictly older authentication time is rejected. References: [Identity Platform accounts.lookup response](https://cloud.google.com/identity-platform/docs/reference/rest/v1/accounts/lookup), [Firebase Admin Node UserRecord](https://github.com/firebase/firebase-admin-node/blob/main/src/auth/user-record.ts), [Admin SDK checkRevoked tests](https://github.com/firebase/firebase-admin-node/blob/main/test/unit/auth/auth.spec.ts), and [Firebase decoded ID token](https://firebase.google.com/docs/reference/admin/node/firebase-admin.auth.decodedidtoken). The local correction accepts the SDK's documented optional-field behavior, rejects `disabled=true` and malformed present values, rejects malformed present `validSince`, and rejects `auth_time < validSince`. It is not deployed. Remote `private-storage` v1 embeds the older shared auth helper and is affected; corrective deployment scope is both functions, pending separate approval.
- **Firebase rules:** live root `.read` and `.write` remain false. Device tokens are readable and writable only under the caller's UID with bounded key/field validation. Future business-data paths remain denied. No rules were changed. Realtime Database `/` currently has no data.
- **Current Firebase Spark meters:** the Firebase console showed Realtime Database storage at 299 B of 1 GB, downloads at 346.7 KB of 10 GB for the month, and Authentication chart peaks of 5 DAU and 5 MAU for the displayed December period. SMS showed no usage. These are console snapshots, not a prediction of future use.
- **Current Supabase Free meters:** For the Dec 6, 2026–Jan 6, 2027 cycle, Dashboard showed database 0.027/0.5 GB (5%), logs 0.001/1 GB (<1%), MAU 1/50,000, Edge Function invocations 8/500,000, egress 0/5 GB, cached egress 0/5 GB, third-party MAU 0/50,000, storage 0/1 GB, Realtime connections 0/200 and messages 0/2,000,000. A read-only SQL aggregate showed 11.4 MB database size and no storage objects; one Auth row was counted without reading account identifiers. Dashboard usage can lag by up to an hour, and some meters up to 24 hours.
- **OpenRouteService:** `route-provider` remains undeployed and is outside Phase 04, so this DriveVerse deployment made no observed ORS requests. No claim is made about unrelated use or the account-wide external ORS quota; that account-level meter was not available from the connected project checks.
- **Current deployment decision:** the existing hosted deployment remains in place, but Phase 04 final acceptance is **NO-GO for closure** until valid Firebase-session calls, the authenticated profile-photo lifecycle and remaining user acceptance flows are verified. No deployment command is authorized or needed by this read-only refresh.

## Hosted Phase 04 deployment outcome — 2026-12-12

- Deployment target: Firebase `driveverse-2bc26` (Spark) and Supabase `ncxjwirolzxdegvbywxv` (`ACTIVE_HEALTHY`, Free). The Supabase Dashboard confirmed Firebase third-party Auth enabled. Native Supabase Email authentication was disabled after the owner confirmed it was not required; its existing user was retained. No Firebase configuration, IAM grant, billing, or plan was changed.
- Applied exactly these four migrations to the hosted project: `20261208000000_driveverse_private_profile_photos.sql`, `20261209000000_driveverse_shared_rate_limits.sql`, `20261210000000_restrict_rls_auto_enable_execute.sql`, `20261212000000_restrict_rate_limit_table_grants.sql`. Remote and local migration histories match. No reset or destructive database operation was run.
- `profile-photos` is private, limited to 2 MiB, and allows JPEG/PNG/WebP. Its restrictive policy denies direct anon/authenticated Storage access. The other four buckets were not modified. Rate-limit table RLS is enabled, direct grants are absent for `anon`, `authenticated`, and `service_role`, and `service_role` retains EXECUTE on the rate-limit RPC. `rls_auto_enable()` remains owned by `postgres` with its body and `ensure_rls` event-trigger relationship unchanged; direct EXECUTE is denied to client roles and the trigger remains enabled.
- Refreshed Security Advisor: the two `rls_auto_enable()` EXECUTE findings cleared. The leaked-password protection finding remains because Supabase Free does not provide that feature. Native Supabase Email is disabled and Firebase third-party Auth is enabled, so the warning is non-applicable to the app's Firebase login path; it remains a dashboard warning and the Advisor is not warning-free.
- Uploaded only `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON` from the locally verified credential using a protected temporary environment file. Both hosted secret fingerprints matched the local expected values. The temporary file was removed. Platform-provided `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` were not overridden. No secret value is recorded.
- Deployed only `private-storage` and `provision-firebase-role`, both active with `verify_jwt=false` at the Supabase gateway so Firebase ID tokens reach the handlers. The handlers retain mandatory Firebase signature/project/time/UID checks, account existence/disabled/revocation checks, and resource ownership checks. `route-provider` and `test-notification` remain undeployed. No valid Firebase token was used against hosted functions. No-auth and malformed-token calls returned HTTP 401 for each function; unauthenticated profile-photo read returned HTTP 400 (denied).
- The original hosted debug APK was built with live Firebase (`FIREBASE_USE_EMULATORS=false`) and the hosted Supabase URL. Artifact: `android/app/build/outputs/apk/debug/app-debug.apk` (SHA-256 `e2609751c9d140e6bef7db87fc47de34410af81e02d141cadcfd0ac03375aeb8`). It was installed on a connected `SM-S918B`; the Compose navigation and Room migration instrumentation tests passed 2/2. After those tests, package queries found `com.driveverse.app` absent; whether the runner removed it and whether local data remained are unknown. In the later authorized accordion task, the owner approved `adb install -r`; the updated APK is now installed and launched. Current APK hash and physical smoke are recorded in `docs/development/PROGRESS.md` and `docs/testing/TEST_STRATEGY.md`.
- Previously reviewed usage was within Firebase Spark and Supabase Free limits. The deployment added two functions, four migrations, an empty private photo bucket, and a few smoke-test requests. No new quota snapshot was taken; no upgrade, billing change, or extra IAM grant was made.
- **Deployment completed; Phase 04 sign-off remains NO-GO / IN PROGRESS.** Remaining work is valid-Firebase-token hosted function verification, authenticated photo lifecycle and app login/profile flows, and current app preference persistence checks. The updated APK is installed; the earlier missing-package state was resolved with the owner's fresh-install authorization. These runtime checks are separate from migration/function deployment success.

### Deployment commands executed

Target was explicitly pinned to `ncxjwirolzxdegvbywxv`. The four migrations were first dry-run and then applied; the secret upload used a protected temporary env file containing exactly the two approved names, which is intentionally not preserved.

```powershell
npx --yes supabase@3.5.0 db push --remote=ncxjwirolzxdegvbywxv --dry-run
npx --yes supabase@3.5.0 db push --remote=ncxjwirolzxdegvbywxv --skip-vault --yes
npx --yes supabase@3.5.0 secrets set --remote=ncxjwirolzxdegvbywxv --env-file <protected-temporary-phase04-env-file> --yes
npx --yes supabase@3.5.0 functions deploy private-storage --remote=ncxjwirolzxdegvbywxv --use-api --no-verify-jwt --yes
npx --yes supabase@3.5.0 functions deploy provision-firebase-role --remote=ncxjwirolzxdegvbywxv --use-api --no-verify-jwt --yes
```

`--no-verify-jwt` only disables the Supabase gateway JWT check. The function handlers continue to require and validate Firebase authentication.

### Historical hosted Phase 04 pre-deployment snapshot — 2026-12-12

The following preflight text records state before the authorized deployment above. It is retained for audit history; current settings are in the deployment outcome section.

- Firebase project `driveverse-2bc26` remains on Spark with Firebase Email/Password and Google providers enabled. The existing live-config debug APK, Android registration, debug certificate and OAuth clients match. A device sign-in was not run. The local dedicated service account has a verified OAuth exchange and effective `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create`; no IAM grant was added.
- Supabase project `ncxjwirolzxdegvbywxv` remains healthy on Free with Firebase third-party Auth enabled. Prior read-only inspection found no applied project migrations, no deployed functions, no application tables, and five private empty buckets. The current Auth provider page shows native Email enabled, sign-up enabled and email confirmation enabled. A read-only aggregate query found one account with email-provider metadata; no user identifiers were read. The Android app uses Firebase Auth and has no Supabase password sign-in path, but disabling the native provider could affect that existing account. Do not disable it until its owner/use is confirmed. The leaked-password warning remains applicable; the Free plan does not include leaked-password protection. See [Supabase third-party Auth](https://supabase.com/docs/guides/auth/third-party/overview), [Firebase Auth integration](https://supabase.com/docs/guides/auth/third-party/firebase-auth), and [Supabase plans](https://supabase.com/pricing).
- Security Advisor still reports three warnings: anon and authenticated EXECUTE on `public.rls_auto_enable()` and disabled leaked-password protection. Catalog review found the zero-argument `SECURITY DEFINER` function owned by `postgres`, `search_path=pg_catalog`, not an extension member; enabled `ensure_rls` invokes it at DDL end for public table creation. It is a project-created helper, not identified as a platform-managed trigger. The function body catches/logs errors rather than rethrowing, a residual fail-open risk if enabling RLS fails.
- Local reviewed migrations are `20261208000000_driveverse_private_profile_photos.sql` (only the private 2 MiB profile-photo bucket and restrictive direct-client policy), `20261209000000_driveverse_shared_rate_limits.sql` (existing shared hashed-subject limiter only), `20261210000000_restrict_rls_auto_enable_execute.sql` (revoke direct EXECUTE from PUBLIC, anon, authenticated and service_role; preserve owner, body and event trigger), and `20261212000000_restrict_rate_limit_table_grants.sql` (remove direct table grants from PUBLIC, anon, authenticated and service_role; retain only RPC EXECUTE for service_role). No other bucket is touched. No route-provider or test-notification deployment is included.
- Local Supabase 3.5.0 applied three new migration versions to the existing local database; the profile-photo version was already recorded locally. Revised pgTAP passed 25/25, including limiter table/function ACLs and RLS, storage policy, profile bucket, anon/authenticated helper execution denial, trigger enablement, automatic RLS behavior, and rate-limit RPC operation under service_role without direct table grants. The local image lacked the hosted helper; the test created a transaction-only fixture copied from the hosted definition. Deno suite passed 38/38, and `deno check` passed for both Phase 04 function entrypoints.
- The exact requested hosted dry-run targeted `DriveVerse` / `ncxjwirolzxdegvbywxv` (`production`) and listed exactly those four migrations. It returned `dryRun=true`; no migration was applied. The current hosted Security Advisor therefore remains unchanged.
- Hosted secret names were previously confirmed, but values remain opaque. The only custom values required by these two functions are `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON`. `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` are platform-provided and must not be overridden. `FIREBASE_DATABASE_URL`, `FIREBASE_DEV_UIDS` and ORS variables are not required by this Phase 04 function set. Local credential validity is confirmed; hosted value validity and function runtime require post-deploy smoke tests.
- Previously reviewed quota snapshot: no included Supabase Free quota exceeded (database about 5%, one MAU, no material egress/storage/function/realtime/log usage); Firebase Spark showed two DAU/two MAU and no SMS usage. Dashboard metrics can lag. No upgrade, billing change or paid API is in scope. See [Firebase plan limits](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans) and [Supabase quotas](https://supabase.com/docs/guides/platform/billing-on-supabase).
- **Recommendation: NO-GO as-is.** The ACL migration is ready but not remotely applied, and the third warning is still applicable while native Supabase Email remains enabled with one account of unknown ownership/use. Hosted function runtime checks are post-deployment checks, not pre-deployment gates. No remote migration, function, bucket, secret, provider, IAM or billing setting was changed.

The dated environment reviews below are historical snapshots; the deployment outcome at the top of this document is the current record.

## Environment review — 2026-12-09

- The ignored root `.env`, `android/local.properties`, `google-services.json`, and `supabase/functions/.env` were checked without printing configured values. Android contains public Firebase/Supabase/map configuration only. Gradle accepts dotted and uppercase aliases. The local Edge env is loaded explicitly; the root `.env` is not automatically loaded by Gradle or Functions.
- Firebase project ID, project number, RTDB hostname and Android package `com.driveverse.app` match the local target configuration. The package registration is present in Google Services JSON. Firebase emulator rules pass 5/5. Current remote checks could not resolve Firebase hosts; Firebase Spark was last confirmed read-only earlier on 2026-12-09.
- Supabase CLI 3.5.0 and Docker Engine 29.10.1 started the local stack. Local Functions served with the explicit env file, local Supabase-managed URL/anon/service-role variables were provided, and a zero-row PostgREST probe of the rate-limit relation returned 200. Current hosted probes failed at DNS resolution; the Free plan was last confirmed read-only earlier the same day.
- Configured ORS daily caps are within the Edge maxima. Source reads the key only in the trusted `route-provider` function. The current Deno suite passes 30/30, including user/account daily and per-minute limits, cache reuse/expiry, fail-closed caps and sanitized provider 429 handling. A live ORS request and current account quotas were not verified in this run.
- `FIREBASE_DEV_UIDS` has one local UID. The sender verifies Firebase identity, requires the allowlist and reads only the caller's own device tokens. Local unauthenticated notification requests returned 401. No test notification was sent.
- `FIREBASE_SERVICE_ACCOUNT_JSON` is an empty JSON object, not a usable dedicated service account. Its identity, OAuth exchange, required effective IAM permissions and direct/inherited grants cannot be verified. No role was changed.
- `.env`, `supabase/functions/.env`, `android/local.properties`, `google-services.json`, service-account paths, logs and build outputs are ignored and untracked. No remote rule, SQL migration, function, bucket, secret, or notification was deployed or changed. No billing or plan changes were made.

### FCM verification recheck — 2026-12-09

- The Firebase Android project/package still match, while local debug remains emulator-enabled/live-disabled. ADB server startup failed on both the default and alternate port; Gradle distribution download failed at DNS; Supabase CLI is unavailable and Docker API access is denied. The root and Function development UID allowlists differ. No device install/token/permission, authenticated UID match, live IAM review, FCM HTTP v1 validation-only request, or notification send was completed. The test endpoint's `MILESTONE` payload also does not render the requested test title/body. Notification delivery remains unverified.

## Runtime separation

| Runtime | Allowed configuration | Source and current state |
|---|---|---|
| Android APK | Firebase project ID/number and Android registration from Google Services JSON; RTDB URL from local properties; Supabase URL, project ref and publishable key; public map style URL | Gradle reads `android/local.properties` and `google-services.json`. Emulator mode forces `demo-driveverse`; the property loader accepts dotted and uppercase aliases. APK scan result is recorded in the Phase 03 progress record. |
| Supabase Edge Functions | Phase-specific custom values only | The deployed Phase 04 functions use hosted `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON`; their non-disclosing hosted fingerprints matched the locally verified expected values. Other custom variables are scoped to functions that were not deployed. Never place these values in Android. |
| Supabase Edge runtime | Supabase URL and service credentials | Local status confirms `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, and `SUPABASE_ANON_KEY` are supplied by the local stack. Hosted functions receive platform-provided credentials; they were not overridden or read back in plaintext. Server credentials remain server-side. |

`SUPABASE_SERVICE_ROLE_KEY` bypasses row-level security. It must remain server-side. A publishable key is designed for client use with appropriate RLS. Supabase also exposes the newer named `SUPABASE_SECRET_KEYS` and `SUPABASE_PUBLISHABLE_KEYS` maps; this implementation currently uses the legacy service-role variable supplied by the platform. See [Supabase Edge Function environment variables](https://supabase.com/docs/guides/functions/secrets).

## Hosted Android integration APK (deployment artifact)

The Android build accepts Gradle project properties before consulting environment variables or `android/local.properties`. This lets a hosted-integration debug APK select live Firebase without editing ignored local configuration. The existing local properties currently point at Firebase project `driveverse-2bc26` and the configured hosted Supabase URL/ref; the Supabase account, project availability, plan and backend state still require a read-only dashboard check.

From the repository root, run:

```powershell
Push-Location android
.\gradlew :app:assembleDebug -P "firebase.useEmulators=false" -P "firebase.useLive=true"
Pop-Location
```

This hosted build uses the Supabase URL and publishable key from ignored `android/local.properties`; the key matches the active default key for the hosted project. No privileged secret is included in Android. The debug BuildConfig selects live Firebase (`FIREBASE_USE_EMULATORS=false`) and project `driveverse-2bc26`, plus the hosted Supabase URL. The artifact is `android/app/build/outputs/apk/debug/app-debug.apk`; it was installed on `SM-S918B` for connected instrumentation. After tests completed, package queries found it absent. No subsequent device interaction was performed, and local app-data retention is unknown.

The default debug build remains emulator-oriented; `firebase.useEmulators=false` and `firebase.useLive=true` are per-build switches. Release builds remain disabled unless the existing release safeguards and explicit live settings are satisfied. This is a debug integration artifact, not a production release.

### Historical live preflight — 2026-12-11 (superseded)

- Read-only Firebase Console inspection confirmed project `driveverse-2bc26` is on the Spark plan. The Google provider toggle still needs verification; local Android registration and debug signing match, but this does not prove live Google sign-in.
- Supabase tools verified project ref `ncxjwirolzxdegvbywxv`, URL `https://ncxjwirolzxdegvbywxv.supabase.co`, `ACTIVE_HEALTHY`, `ap-southeast-1`, PostgreSQL 17.12.0, and the Free plan. A read-only SQL query succeeded. The remote migration list is empty, no Edge Functions are deployed, and there are no application tables in `public`.
- Five existing Storage buckets are private and contain zero objects. `storage.objects` has RLS enabled and no policies. The Phase 04 migration now changes only `profile-photos` to private, 2 MiB, JPEG/PNG/WebP and adds the restrictive policy for that bucket. The four future-feature buckets are left untouched.
- Supabase security checks, rechecked 2026-12-12, report three warnings: separate findings for `public.rls_auto_enable()` being `SECURITY DEFINER` and executable by `anon` and `authenticated`, plus disabled leaked-password protection in Supabase Auth. These findings have not been changed.
- The ignored Android `SUPABASE_PUBLISHABLE_KEY` now matches the active default publishable key for this project. Its value was not printed or committed.
- Firebase Console provider enablement, hosted third-party Firebase Auth settings, Edge Function secret presence, and effective Firebase IAM are not exposed by the connected read-only tools. Local `FIREBASE_SERVICE_ACCOUNT_JSON` is an empty object. No privileged function is ready for deployment.
- The current Edge Function verifier checks Firebase JWT signature, project issuer/audience, time claims and UID, but does not check disabled accounts or revoked refresh tokens. Firebase documents that revocation checking requires an Auth backend status lookup, adding a network request; add and test the check before enabling hosted privileged functions. See [Firebase session management](https://firebase.google.com/docs/auth/admin/manage-sessions) and [Identity Platform UserInfo](https://docs.cloud.google.com/identity-platform/docs/reference/rest/v1/UserInfo).
- Current Deno tests pass 30/30, four function entry points pass `deno check`, and the touched TypeScript files pass `deno fmt --check`. Android `testDebugUnitTest` passes 24/24, `compileDebugAndroidTestKotlin` succeeds, and the hosted debug APK assembles with live Firebase selected. A final `lintDebug` attempt stalled during lint analysis and was interrupted; the earlier Phase 04 lint pass remains recorded in `docs/development/PROGRESS.md`. The revised pgTAP plan, instrumentation execution, device runtime, and live authentication/Storage/FCM requests remain unverified.
- No hosted migration, bucket, secret, function, IAM grant, Firebase provider or billing configuration was changed.

## Free-tier quota notes — 2026-12-11

- **Firebase Spark:** Realtime Database includes 1 GB stored data, about 360 MB of downloads per day (about 10 GB/month), and 100 simultaneous connections. Firebase lists Cloud Messaging as a no-cost product. Spark email verification is limited to 1,000 emails/day and password resets to 150/day. See [Firebase pricing](https://firebase.google.com/pricing), [Realtime Database limits](https://firebase.google.com/docs/database/usage/limits), and [Authentication limits](https://firebase.google.com/docs/auth/limits).
- **Supabase Free:** 500 MB database per project, 1 GB Storage, 5 GB uncached plus 5 GB cached egress, and 500,000 Edge Function invocations; it also includes 2 million Realtime messages and 200 peak connections. Free projects pause after seven days of inactivity. Exceeding included usage does not bill the Free plan, but after its grace period the project API can be restricted with HTTP 402. See [Supabase billing and quotas](https://supabase.com/docs/guides/platform/billing-on-supabase), [Storage pricing](https://supabase.com/docs/guides/storage/pricing), [Edge Function pricing](https://supabase.com/docs/guides/functions/pricing), and [over-quota behavior](https://supabase.com/kb/faqs/platform/exceed-egress-quota).
- Current plan names were verified read-only (Firebase Spark; Supabase Free), but remaining quota/usage was not available. The five hosted Storage buckets are empty. No upgrade, billing link, or paid resource was added. These plan limits can change and do not guarantee availability or scale.

Copy `android/local.properties.example` to `android/local.properties`; keep the real SDK path and do not check the file in. Copy only the public values into these local property names:

```properties
firebase.projectId=<FIREBASE_PROJECT_ID>
firebase.projectNumber=<FIREBASE_PROJECT_NUMBER>
firebase.databaseUrl=<FIREBASE_DATABASE_URL>
supabase.url=<SUPABASE_URL>
supabase.projectRef=<SUPABASE_PROJECT_REF>
supabase.publishableKey=<SUPABASE_PUBLISHABLE_KEY>
map.styleUrl=<MAP_STYLE_URL>
```

Do not copy any service-account JSON, service-role key, ORS API key, password, or development UID into Android properties. Debug builds default to the local Auth and RTDB emulators; `.firebaserc` selects `demo-driveverse` for local emulation only. Select live Firebase either with per-build Gradle properties (`-P "firebase.useEmulators=false" -P "firebase.useLive=true"`) or with those same values in ignored `local.properties`, after matching project values and confirming Spark/no-billing status.

Start local Auth and RTDB emulators from the repository root:

```powershell
firebase emulators:start --project demo-driveverse --only auth,database
```

Run the rules tests in a second terminal:

```powershell
npm --prefix firebase install
npm --prefix firebase test
```

Do not deploy the demo alias. The emulator contains synthetic test data only.

## Supabase local setup

The root `.env` is not an Edge Function environment file. Local Functions read `supabase/functions/.env` when the local stack starts, or a file explicitly passed to `supabase functions serve --env-file <path>`. Keep that file ignored. The Supabase CLI/local stack provides local Supabase URL and service credentials; hosted Edge Functions receive their platform-provided URL and service credentials. Do not put a service-role key in Android or the hosted Function secret list unless deliberately using a separately created key.

After installing the free Supabase CLI and a Docker-compatible local runtime, from the repository root:

```powershell
Copy-Item supabase/.env.example supabase/functions/.env
supabase start
supabase test db
supabase functions serve --env-file supabase/functions/.env
```

On 2026-12-12, local Supabase CLI 3.5.0 started and the revised migration set was applied to the existing local database without reset or volume deletion. `supabase test db` passed 25/25. `deno task test` passed 38/38; `deno check` passed for the two Phase 04 function entrypoints. The pgTAP suite used a transaction-only fixture for the hosted `rls_auto_enable` helper because the local image does not include that hosted project object. Do not run `supabase db reset` when the local database may contain data.

## Edge Function secrets and safeguards

- For Phase 04 `private-storage` and `provision-firebase-role`, custom hosted secrets required are only `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON`. The ignored local service-account value targets `driveverse-2bc26`; its non-disclosing OAuth exchange and effective `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create` permissions were verified. Hosted secret fingerprints matched the expected local values; no plaintext read-back was used.
- `FIREBASE_DATABASE_URL` is not read by these two functions. `FIREBASE_DEV_UIDS` is used only by `test-notification`; ORS key/caps are used only by `route-provider`. None of those are in the Phase 04 deployment set.
- `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` are supplied by the Supabase runtime and must not be uploaded or overridden. The service role remains server-side and is not sent to Android.
- `OPENROUTESERVICE_API_KEY` is read only by `supabase/functions/route-provider/handler.ts`, invoked by `route-provider/index.ts`. Android BuildConfig has no ORS key field. The key is in ignored `supabase/functions/.env`; the root duplicate was removed. Local Functions loaded the explicit env file, but no live ORS request was made in this review.
- `ORS_DIRECTIONS_DAILY_LIMIT`, `ORS_GEOCODING_DAILY_LIMIT`, and `ORS_POI_DAILY_LIMIT` are required and must be positive and no higher than the Edge Function maxima. Missing or invalid values fail closed. The implementation enforces per-user and aggregate per-account rolling daily and per-minute request windows; only hashed subjects are stored. Current configured daily values are below the published Standard defaults, but the key owner's dashboard may show lower limits.
- `FIREBASE_DEV_UIDS` is a comma-separated list of Firebase UIDs allowed to invoke the development-only self-device notification sender. The function verifies the Firebase ID token first, accepts only an empty request body, limits the sender to five requests per UID per ten minutes, and reads only that UID's device tokens through RTDB rules. An empty/missing list denies every caller.

Hosted secret values are opaque and must not be retrieved or printed. The two approved secret values were set and their non-disclosing fingerprints matched the local expected values. Hosted valid-token runtime remains unverified. FCM is outside the Phase 04 deployment set.

## Historical pre-deployment checks and gate (superseded)

OAuth and effective Firebase IAM were verified previously and were not repeated. This assessment was superseded by the owner-authorized deployment documented above.
## Historical live deployment preparation (executed later)

This was the pre-deployment recommendation and command plan. The project owner subsequently authorized and completed the scoped deployment recorded above. Firebase Spark and Supabase Free remain required; do not link billing, add payment details, or upgrade.

The hosted secret update must use a protected, ignored temporary env file containing only `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON`, populated from the locally verified credential without printing it. Do not use the full local Functions env file: it contains values for functions outside Phase 04. Never set `SUPABASE_URL` or `SUPABASE_SERVICE_ROLE_KEY`; Supabase supplies those values to Edge Functions. Supabase does not offer a plaintext read-back for saved secret values.

The following commands are retained as the reviewed plan; the exact target-pinned execution commands are recorded above:

```powershell
# Reconfirm the exact migration set without applying it.
npx --yes supabase@3.5.0 db push --remote=ncxjwirolzxdegvbywxv --dry-run

# Apply only the reviewed migrations; skip unrelated Vault settings.
npx --yes supabase@3.5.0 db push --remote=ncxjwirolzxdegvbywxv --skip-vault --yes

# Upload only the two Phase 04 custom secrets from the protected env file.
npx --yes supabase@3.5.0 secrets set --remote=ncxjwirolzxdegvbywxv --env-file <protected-phase04-env-file> --yes

# Deploy only the two approved Phase 04 functions.
npx --yes supabase@3.5.0 functions deploy private-storage --remote=ncxjwirolzxdegvbywxv --use-api --no-verify-jwt --yes
npx --yes supabase@3.5.0 functions deploy provision-firebase-role --remote=ncxjwirolzxdegvbywxv --use-api --no-verify-jwt --yes
```

`--no-verify-jwt` disables only Supabase's gateway JWT check so Firebase ID tokens can reach the handler. Both handlers must keep mandatory Firebase signature/project/time/UID verification, Firebase account existence/disabled/revocation checks, and resource ownership validation. Do not deploy `route-provider` or `test-notification`.

### Recovery and post-deployment checks

- If a future migration application fails, stop before any further deployment. Do not reset the remote database or grant helper EXECUTE back. Resolve by a reviewed forward-only migration; the private-photo upsert is limited to `profile-photos`, and the other four buckets remain untouched.
- If a function fails, do not upload additional secrets or weaken handler auth. Inspect sanitized function logs, correct the issue locally, rerun Deno checks, and deploy the reviewed fix. Remove a newly created hosted function only if separately approved.
- Unauthenticated calls returned 401; malformed-token calls returned 401; unauthenticated profile-photo read returned 400. Valid-account calls, cross-owner object path denial, and the photo upload/download/delete lifecycle still require verification with a development account. Never print or store the Firebase token or signed URL in logs.
- The refreshed Security Advisor cleared both `rls_auto_enable()` client EXECUTE findings. The enabled `ensure_rls` trigger remains. The leaked-password finding remains because the plan does not offer leaked-password protection, while native Supabase Email is disabled and Firebase third-party Auth is enabled.
- Hosted secret fingerprints match the expected local values without plaintext read-back. Account-state behavior with a real Firebase token and photo lifecycle remain post-deployment runtime checks.
