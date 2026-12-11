# Cloud Configuration and Deployment Gate

## Environment review — 2026-12-09

- The ignored root `.env`, `android/local.properties`, `google-services.json`, and `supabase/functions/.env` were checked without printing configured values. Android contains public Firebase/Supabase/map configuration only. Gradle accepts dotted and uppercase aliases. The local Edge env is loaded explicitly; the root `.env` is not automatically loaded by Gradle or Functions.
- Firebase project ID, project number, RTDB hostname and Android package `com.driveverse.app` match the local target configuration. The package registration is present in Google Services JSON. Firebase emulator rules pass 5/5. Current remote checks could not resolve Firebase hosts; Firebase Spark was last confirmed read-only earlier on 2026-12-09.
- Supabase CLI 3.5.0 and Docker Engine 29.10.1 started the local stack. Local Functions served with the explicit env file, local Supabase-managed URL/anon/service-role variables were provided, and a zero-row PostgREST probe of the rate-limit relation returned 200. Current hosted probes failed at DNS resolution; the Free plan was last confirmed read-only earlier the same day.
- Configured ORS daily caps are within the Edge maxima. Source reads the key only in the trusted `route-provider` function. Deno tests pass 26/26, including user/account daily and per-minute limits, cache reuse/expiry, fail-closed caps and sanitized provider 429 handling. A live ORS request and current account quotas were not verified in this run.
- `FIREBASE_DEV_UIDS` has one local UID. The sender verifies Firebase identity, requires the allowlist and reads only the caller's own device tokens. Local unauthenticated notification requests returned 401. No test notification was sent.
- `FIREBASE_SERVICE_ACCOUNT_JSON` is an empty JSON object, not a usable dedicated service account. Its identity, OAuth exchange, required effective IAM permissions and direct/inherited grants cannot be verified. No role was changed.
- `.env`, `supabase/functions/.env`, `android/local.properties`, `google-services.json`, service-account paths, logs and build outputs are ignored and untracked. No remote rule, SQL migration, function, bucket, secret, or notification was deployed or changed. No billing or plan changes were made.

### FCM verification recheck — 2026-12-09

- The Firebase Android project/package still match, while local debug remains emulator-enabled/live-disabled. ADB server startup failed on both the default and alternate port; Gradle distribution download failed at DNS; Supabase CLI is unavailable and Docker API access is denied. The root and Function development UID allowlists differ. No device install/token/permission, authenticated UID match, live IAM review, FCM HTTP v1 validation-only request, or notification send was completed. The test endpoint's `MILESTONE` payload also does not render the requested test title/body. Notification delivery remains unverified.

## Runtime separation

| Runtime | Allowed configuration | Source and current state |
|---|---|---|
| Android APK | Firebase project ID/number and Android registration from Google Services JSON; RTDB URL from local properties; Supabase URL, project ref and publishable key; public map style URL | Gradle reads `android/local.properties` and `google-services.json`. Emulator mode forces `demo-driveverse`; the property loader accepts dotted and uppercase aliases. APK scan result is recorded in the Phase 03 progress record. |
| Supabase Edge Functions | Firebase service-account JSON, ORS API key, Firebase dev UID allowlist, and ORS daily caps | Local custom values are in ignored `supabase/functions/.env`; local serve loaded that file for all four functions. The Firebase service-account JSON is currently invalid/empty. Never place these values in Android. |
| Supabase Edge runtime | Supabase URL and service credentials | Local status confirms `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, and `SUPABASE_ANON_KEY` are supplied by the local stack. Hosted Function runtime keys were not queried. Server credentials remain server-side. |

`SUPABASE_SERVICE_ROLE_KEY` bypasses row-level security. It must remain server-side. A publishable key is designed for client use with appropriate RLS. Supabase also exposes the newer named `SUPABASE_SECRET_KEYS` and `SUPABASE_PUBLISHABLE_KEYS` maps; this implementation currently uses the legacy service-role variable supplied by the platform. See [Supabase Edge Function environment variables](https://supabase.com/docs/guides/functions/secrets).

## Firebase local setup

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

Do not copy any service-account JSON, service-role key, ORS API key, password, or development UID into Android properties. Debug builds default to the local Auth and RTDB emulators; `.firebaserc` selects `demo-driveverse` for local emulation only. Live Firebase requires an explicit `firebase.useEmulators=false` and `firebase.useLive=true` in `local.properties`, matching project values, and confirmed Spark/no-billing status.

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

Run the Deno Edge Function suite with `cd supabase; deno task test`. Current results are Deno 26/26 and pgTAP 13/13. Do not run `supabase db reset` when the local database may contain data. The local Function runtime served all four existing functions using the explicit ignored env file; no authenticated provider request was made.

## Edge Function secrets and safeguards

- `FIREBASE_PROJECT_ID` and `FIREBASE_DATABASE_URL` must identify the confirmed Firebase development project.
- `FIREBASE_SERVICE_ACCOUNT_JSON` must be a valid JSON object for the dedicated account in `driveverse-2bc26`. The current local value is empty and does not contain the required account fields. The server code needs Auth user lookup/update for the fixed `authenticated` custom claim and FCM message creation; it does not use a service-account token to read RTDB. The exact effective grants must be `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create`, with no broader direct or inherited roles.
- `OPENROUTESERVICE_API_KEY` is read only by `supabase/functions/route-provider/handler.ts`, invoked by `route-provider/index.ts`. Android BuildConfig has no ORS key field. The key is in ignored `supabase/functions/.env`; the root duplicate was removed. Local Functions loaded the explicit env file, but no live ORS request was made in this review.
- `ORS_DIRECTIONS_DAILY_LIMIT`, `ORS_GEOCODING_DAILY_LIMIT`, and `ORS_POI_DAILY_LIMIT` are required and must be positive and no higher than the Edge Function maxima. Missing or invalid values fail closed. The implementation enforces per-user and aggregate per-account rolling daily and per-minute request windows; only hashed subjects are stored. Current configured daily values are below the published Standard defaults, but the key owner's dashboard may show lower limits.
- `FIREBASE_DEV_UIDS` is a comma-separated list of Firebase UIDs allowed to invoke the development-only self-device notification sender. The function verifies the Firebase ID token first, accepts only an empty request body, limits the sender to five requests per UID per ten minutes, and reads only that UID's device tokens through RTDB rules. An empty/missing list denies every caller.

The current service-account JSON is an empty object. It cannot exchange an OAuth token or identify a principal, so target-project membership and the three required IAM permissions remain unverified. Do not use the FCM sender until a valid dedicated identity has only the required Auth user get/update and FCM message-create grants and an intended development device token is available.

## Exact resolution steps

1. The public Firebase project ID, project number, database hostname and Android registration match local configuration. Keep emulator mode enabled for local development; live Firebase remains opt-in.
2. Replace the empty `FIREBASE_SERVICE_ACCOUNT_JSON` in `supabase/functions/.env` with a valid dedicated service-account JSON for `driveverse-2bc26`. Never put the JSON in Android config, source, Git or chat.
3. Review direct and inherited IAM bindings and verify exactly `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create`; remove all broader grants. Do not grant RTDB access or use FCM before this check.
4. Local `functions serve --env-file supabase/functions/.env` and local PostgREST access now work. The Docker Desktop CLI directory must be added to the current shell's PATH when it is not already present. Do not reset the local database or delete Docker volumes.
5. `FIREBASE_DEV_UIDS` and ORS caps are configured locally. Recheck hosted secret names and provider-specific quotas read-only when network access is available. Keep the sender fail-closed and test FCM only against the intended development device.
6. Remote Firebase/Supabase DNS and Firebase CLI reauthentication must be restored to refresh live connectivity and Spark/Free checks. Do not link, push or deploy without separate explicit authorization.
## Live deployment preparation (not executed)

No live deployment is authorized by this review. Before any later deployment, confirm the exact development project IDs and refs, Firebase Spark and Supabase Free plans, account-specific ORS quotas, current schema/rules, and local security test results. Do not enable billing, add a payment method, or upgrade either free plan.

The deployment commands below are reference-only. Never substitute `demo-driveverse` as a live project:

```powershell
firebase use --add CONFIRMED_FIREBASE_DEV_PROJECT_ID
firebase deploy --only database --project CONFIRMED_FIREBASE_DEV_PROJECT_ID

supabase link --project-ref CONFIRMED_SUPABASE_DEV_PROJECT_REF
supabase db push --project-ref CONFIRMED_SUPABASE_DEV_PROJECT_REF
supabase functions deploy provision-firebase-role --project-ref CONFIRMED_SUPABASE_DEV_PROJECT_REF --no-verify-jwt
supabase functions deploy private-storage --project-ref CONFIRMED_SUPABASE_DEV_PROJECT_REF --no-verify-jwt
supabase functions deploy route-provider --project-ref CONFIRMED_SUPABASE_DEV_PROJECT_REF --no-verify-jwt
supabase functions deploy test-notification --project-ref CONFIRMED_SUPABASE_DEV_PROJECT_REF --no-verify-jwt
```

Each function configured with `verify_jwt = false` performs Firebase JWT validation in its handler. Do not remove that validation. Review storage bucket-name conflicts and the restrictive policy before any migration.
