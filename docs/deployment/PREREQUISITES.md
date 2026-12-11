# Phase 03 Prerequisite Verification — 2026-12-09

This record separates local verification from live cloud state. No configured cloud secret or key value is recorded here. Phase 03's local integration foundation is complete as of 2026-12-11; this record documents remaining live-use and deployment gates. No remote deployment is authorized by this verification.

## Configuration and runtime separation

| Runtime/check | Result | Evidence and remaining limitation |
|---|---|---|
| Android public configuration | PASS | `android/local.properties` contains Firebase project ID/number/database URL, Supabase URL/ref/publishable key and public map-style URL only. Its Firebase and Supabase identifiers match the root environment; Google Services JSON matches the Firebase project and registers `com.driveverse.app`. Debug BuildConfig uses the `demo-driveverse` Firebase emulator. |
| Firebase project and database identity | PASS locally | Project ID, project number and RTDB URL hostname match the target `driveverse-2bc26`; Firebase client configuration contains the matching Android package registration. A fresh authenticated console/API check was unavailable because outbound DNS failed and the local Firebase CLI session needs reauthentication. |
| Edge Function custom environment | PARTIAL | `supabase/functions/.env` is ignored and is passed explicitly to local `functions serve`. ORS key, Firebase project/database identifiers, one development UID and bounded daily caps are present. `FIREBASE_SERVICE_ACCOUNT_JSON` is an empty JSON object, not a usable service account credential. |
| Supabase-managed Edge variables | PASS locally | The local Supabase stack provides its local URL, anon key and service-role key; a zero-row PostgREST probe to the local rate-limit table returned 200. Hosted Function runtime values were not queried. Do not copy the service-role key to Android or a file. |
| OpenRouteService isolation | PASS in source/config | The key is stored only in the ignored Edge Function env file and read by `route-provider`; Android source/BuildConfig has no server-only key field, and the staged APK scan found no configured key. The live provider was not called in this review. |
| Development allowlist | PASS locally | One syntactically valid local UID is configured. Deno tests cover allowlist and self-only authorization; local unauthenticated calls to the notification endpoint return 401. No test message was sent. |
| Git exclusions | PASS | `.env`, `supabase/functions/.env`, `android/local.properties`, `google-services.json`, service-account paths, logs and build outputs are ignored and untracked. No sensitive-name file is tracked. |
| Firebase/Supabase plans | Historical confirmation only | Firebase Spark and Supabase Free were confirmed read-only earlier on 2026-12-09. Outbound DNS failure prevented refreshing plan status during this run. No billing or subscription change was made. |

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

**Not ready for live cloud use or deployment.** The Firebase service-account JSON is invalid, effective/direct/inherited IAM grants are unverified, live connectivity and current plan checks could not be refreshed, and intended-device FCM delivery is pending. These limitations remain after the project owner's Phase 03 completion status because they concern live-cloud use and deployment. No Firebase rules, Supabase migration, Edge Function, bucket, secret, or notification was deployed or changed.
