# Phase 03 Prerequisite Verification — 2026-12-09

Current status was refreshed on 2026-12-12 in the [cloud deployment gate](CLOUD_CONFIGURATION.md) and [progress record](../development/PROGRESS.md). The dated 2026-12-09 table, earlier same-day hosted preflight and follow-up actions below are historical snapshots; current findings supersede them.

This record separates local verification from live cloud state. No configured cloud secret or key value is recorded here. Phase 03's local integration foundation is complete as of 2026-12-11; this record documents remaining live-use and deployment gates. No remote deployment is authorized by this verification.

## Historical hosted preflight — earlier on 2026-12-12 (superseded)

- The read-only Supabase Security Advisor refresh and Dashboard show three warnings: `anon_security_definer_function_executable` and `authenticated_security_definer_function_executable` for `public.rls_auto_enable()`, plus `auth_leaked_password_protection`. The dashboard did not show zero warnings. The assessment remains open; no function, event trigger or privilege was changed.
- OAuth exchange succeeded for the local service-account value matching Firebase project `driveverse-2bc26`. Google `testIamPermissions` confirmed all three required permissions: `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create`. No IAM grant was added; token material was kept out of output.
- The revised local pgTAP suite passed 13/13. Focused Firebase JWT/account tests passed 16/16. The hosted dry-run with Supabase CLI 3.5.0 targeted `ncxjwirolzxdegvbywxv` (`production`) and listed one pending migration, `20261208000000_driveverse_private_storage_and_rate_limits.sql`; it confirmed `dryRun=true` and did not apply it.
- Hosted secret names include Firebase project ID, database URL, service-account JSON and development UID allowlist. Supabase does not reveal saved secret values; only local credential OAuth/IAM validity was proven. No Edge Functions are deployed, so hosted credential values and authenticated runtime remain unverified.
- Supabase Free usage showed no included quota exceeded and the spend cap enabled. Firebase Spark Auth usage showed 2 DAU/2 MAU and no SMS usage. Detailed usage and limits are in the [current cloud deployment gate](CLOUD_CONFIGURATION.md).
- **Deployment recommendation: NO-GO.** Security warnings remain, the hosted secrets/runtime cannot be exercised without deployed functions, and no live Firebase ID token was tested against the hosted gateway. No cloud configuration or resource was modified.

## Configuration and runtime separation

| Runtime/check | Result | Evidence and remaining limitation |
|---|---|---|
| Android public configuration | PASS | `android/local.properties` contains Firebase project ID/number/database URL, Supabase URL/ref/publishable key and public map-style URL only. Its Firebase and Supabase identifiers match the root environment; Google Services JSON matches the Firebase project and registers `com.driveverse.app`. Debug BuildConfig uses the `demo-driveverse` Firebase emulator. |
| Firebase project and database identity | PASS locally | Project ID, project number and RTDB URL hostname match the target `driveverse-2bc26`; Firebase client configuration contains the matching Android package registration. A fresh authenticated console/API check was unavailable because outbound DNS failed and the local Firebase CLI session needs reauthentication. |
| Edge Function custom environment | PARTIAL | Current ignored env has all required custom variable names and a structurally valid service-account JSON for the target project. OAuth exchange failed at network fetch; exact effective IAM permissions and hosted secret presence remain unverified. |
| Supabase-managed Edge variables | PASS locally | The local Supabase stack provides its local URL, anon key and service-role key; a zero-row PostgREST probe to the local rate-limit table returned 200. Hosted Function runtime values were not queried. Do not copy the service-role key to Android or a file. |
| OpenRouteService isolation | PASS in source/config | The key is stored only in the ignored Edge Function env file and read by `route-provider`; Android source/BuildConfig has no server-only key field, and the staged APK scan found no configured key. The live provider was not called in this review. |
| Development allowlist | PASS locally | One syntactically valid local UID is configured. Deno tests cover allowlist and self-only authorization; local unauthenticated calls to the notification endpoint return 401. No test message was sent. |
| Git exclusions | PASS | `.env`, `supabase/functions/.env`, `android/local.properties`, `google-services.json`, service-account paths, logs and build outputs are ignored and untracked. No sensitive-name file is tracked. |
| Firebase/Supabase plans | PASS — read-only, 2026-12-12 | Firebase Spark and Supabase Free were confirmed in their dashboards. No billing or subscription change was made. |

## Local tools and test results

| Tool/check | Result |
|---|---|
| Docker CLI and engine | PASS — Docker Desktop CLI and Engine 29.10.1. The CLI directory was added to the command process PATH; the system PATH was not changed. |
| Supabase CLI/local stack | PASS — cached Supabase CLI 3.5.0 started the local stack; all ten project containers reported `Up`. No database reset or volume deletion was run. |
| Local Edge serving | PASS — `supabase functions serve --env-file supabase/functions/.env` served all four functions. Unauthenticated requests to all four returned 401. |
| Deno | PASS — all four Function entrypoints pass `deno check`; `deno task test`: 26 passed, 0 failed. Coverage includes Firebase JWT checks, allowlisting, ORS user/account daily and per-minute limits, cache reuse/expiry, invalid cap rejection and sanitized 429 handling. |
| pgTAP | PASS — `supabase test db` exited successfully; `supabase/tests/security.sql` declares 13 assertions. |
| Firebase emulator rules | PASS — `npm test`: 5/5 against the isolated `demo-driveverse` Auth/RTDB emulators. |
| Android | PASS — staged writable checkout: debug assembly, 12/12 unit tests and lint succeeded. OneDrive denied generated build writes in the project checkout. No AVD or connected device was available. |
| Local PostgREST | PASS — zero-row read-only query of `api_rate_limit_events` returned HTTP 200 using the local service role; no rows were fetched. |
| Remote Firebase/Supabase | BLOCKED — current probes could not resolve the remote hosts. Firebase CLI project listing also could not refresh its expired local session. Earlier same-day remote results remain historical evidence only. |

## Remaining prerequisites and exact actions

1. Place the valid dedicated Firebase service-account JSON for `driveverse-2bc26` in `supabase/functions/.env` as `FIREBASE_SERVICE_ACCOUNT_JSON`. It must contain the service-account type, matching project ID, client email and private key. Do not paste it into chat, Android properties, source, or Git. Keep it out of the root environment unless a documented server process specifically needs it.
2. In Google Cloud IAM for `driveverse-2bc26`, inspect the dedicated account's direct and inherited bindings. The only effective permissions should be `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create`; remove broader direct grants and resolve inherited grants at the folder/organization boundary. Do not grant Owner, Editor, Firebase Admin or RTDB Admin. Re-run an effective-permission check after the JSON credential is corrected. These permissions correspond to Firebase Auth account read/update and FCM send operations; see [Firebase Authentication permissions](https://docs.cloud.google.com/iam/docs/roles-permissions/firebaseauth) and [Firebase IAM permissions](https://firebase.google.com/docs/projects/iam/permissions/).
3. When network access is available, reauthenticate the Firebase CLI (`firebase login --reauth`) and refresh Firebase project/plan and Supabase project/plan checks read-only. Keep Spark and Free; do not enable billing.
4. Confirm the OpenRouteService account's current daily/per-minute quotas in its dashboard and keep configured caps at or below those values. The local Deno tests validate application enforcement but do not prove the provider account's current quota.
5. For FCM delivery, install the debug build on the intended development device, sign in with the Firebase UID listed in `FIREBASE_DEV_UIDS`, confirm its own Android device token is registered, and only test after IAM is verified. If that device/token is unavailable, keep delivery marked pending.
6. Remote Supabase migration, Edge Function, Firebase rules and notification actions remain undeployed. Review the target resources and obtain the required separate deployment authorization before any remote write.

The Supabase CLI's raw local status JSON can include generated localhost credentials. Avoid capturing or pasting raw status output. A local status diagnostic in this review displayed only local-stack credentials in the tool transcript; no hosted credential was queried or written to project files, Git, or an Android artifact.

## Deployment gate

**Not ready for deployment as of the final 2026-12-12 preflight.** The revised migration split is ready locally, pgTAP passed 25/25, Deno passed 38/38, and the targeted hosted dry-run lists the four reviewed migrations without applying them. NO-GO remains because the hosted ACL findings are not yet remediated and the native Supabase Email provider is enabled with one account of unknown ownership/use, so leaked-password protection remains applicable. Hosted secret/runtime verification is post-deployment work, not a pre-deployment gate. No Firebase rules, Supabase migration, Edge Function, bucket, secret, Auth provider, IAM grant, or notification was changed. See the [current deployment gate](CLOUD_CONFIGURATION.md).
