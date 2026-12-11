# Test Strategy

No suite was run in Phase 01.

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
