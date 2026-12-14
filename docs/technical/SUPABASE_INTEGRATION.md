# Supabase Phase 03 Integration

Status refreshed 2026-12-12: the Deno suite passes 38/38; `deno check` passes for the two Phase 04 functions; revised local pgTAP passes 25/25. The pinned CLI 3.5.0 dry-run targets `ncxjwirolzxdegvbywxv` and lists four scoped migrations without applying them. Local OAuth and effective Firebase IAM were verified earlier. Three Security Advisor warnings remain; the assessment stays open and deployment is NO-GO. No remote function, migration, bucket, secret, Auth provider, IAM grant, or notification was changed.

**Account-state follow-up — 2026-12-14:** Hosted diagnostic v3 is active on `provision-firebase-role`; no-Bearer requests still receive generic HTTP 401. The owner's authenticated request was rejected at a strict `disabled` field check before revocation or claim provisioning. The exact raw Identity Toolkit response was not retrieved. Local correction now follows the Firebase Admin SDK's documented defaults for omitted `disabled` and `validSince`, fails closed on malformed present values, and rejects sessions strictly older than a valid revocation boundary. `deno task test` passes 45/45; both affected Phase 04 function entrypoints pass `deno check`. The change remains local pending separate deployment approval for both `provision-firebase-role` and `private-storage`.

## Identity boundary

Firebase is the only intended user identity provider. Android sends its Firebase ID token as a Bearer token to protected Edge Functions. The function config sets `verify_jwt=false`; each handler therefore performs mandatory application-level verification of the RS256 signature, `kid`, issuer, audience/project, expiry, issue/auth times and UID. The shared verifier also looks up the account through Identity Platform and rejects missing or explicitly disabled accounts. If `validSince` is present, token `auth_time` is compared in seconds and a session strictly older than the boundary is rejected; equality is accepted. Firebase Admin documents omitted `disabled` as enabled and omitted `validSince` as no revocation boundary. Malformed present account-state values fail closed. Backend failures fail closed. The Identity Toolkit OAuth access token used for account lookup is cached in memory for four minutes per function isolate, but account status is fetched on every authenticated request and is never cached. A cold/expired cached token adds an OAuth request; every request adds the Identity Platform lookup. Tests cover signature, project claims, expiry, documented account defaults, revocation and fail-closed behavior. Hosted diagnostic v3 identified a rejection at the `disabled` field check, but raw account response fields were not read. The local compatibility correction passes regression checks and awaits separate deployment approval; the deployed auth path has not yet been corrected. The hosted Firebase third-party integration is enabled for `driveverse-2bc26`; it supports direct Supabase APIs when the Firebase token has the required role claim, while the Edge Functions retain their own Firebase verification.

## Hosted read-only preflight — refreshed 2026-12-12

- Supabase project `ncxjwirolzxdegvbywxv` is healthy on Free. No application migration was applied, no Edge Functions are deployed, and no application tables exist in `public`. Five existing buckets are private and empty; only `profile-photos` is in the Phase 04 migration scope, leaving the other four untouched.
- Hosted catalog review found `public.rls_auto_enable()` is a zero-argument `SECURITY DEFINER` function owned by `postgres`, with `search_path=pg_catalog`, and is not an extension member. Enabled `ensure_rls` runs on DDL end for table creation and invokes that helper. Evidence indicates a project-created helper, not a Supabase platform-managed event trigger; its creator is unknown. The current ACL grants EXECUTE to `PUBLIC`, `anon`, `authenticated` and `service_role`. The body catches/logs activation errors without rethrowing; this remains a fail-open risk if RLS activation fails.
- Security Advisor still reports two client EXECUTE warnings for that helper and the leaked-password-protection warning. The prepared ACL migration revokes EXECUTE from `PUBLIC`, `anon`, `authenticated` and `service_role` while preserving the owner, function body and event trigger. It has not been applied remotely.
- Supabase Auth Email and sign-up are enabled, with confirmation enabled. An aggregate read-only query found one Auth account with email-provider metadata; no identifiers were fetched. Android uses Firebase Auth and has no Supabase password sign-in call. Keep native Email enabled until the existing account owner/use is confirmed; the leaked-password warning remains applicable. The Free plan does not include leaked-password protection.
- The hosted secrets page lists Firebase project ID, database URL, service-account JSON and development UID names, plus ORS names. For `private-storage` and `provision-firebase-role`, custom secrets required are only `FIREBASE_PROJECT_ID` and `FIREBASE_SERVICE_ACCOUNT_JSON`. `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` are platform-provided and must not be overridden. Saved hosted values cannot be read back; hosted values/runtime need post-deploy tests.
- The pinned CLI dry-run targeted `DriveVerse` / `ncxjwirolzxdegvbywxv` (`production`) and listed `20261208000000_driveverse_private_profile_photos.sql`, `20261209000000_driveverse_shared_rate_limits.sql`, `20261210000000_restrict_rls_auto_enable_execute.sql` and `20261212000000_restrict_rate_limit_table_grants.sql`. It returned `dryRun=true`; no remote write occurred. Local pgTAP passed 25/25, Deno passed 38/38, and both Phase 04 function entrypoints passed `deno check`.

Supabase direct Storage/database access is not used by the Android app. The Phase 04 Edge Function exposes only profile-photo operations, and the migration applies its restrictive no-direct-client policy only to `profile-photos`. Four other private buckets exist in the hosted project, but they are outside the Phase 04 API and migration. Edge Functions use service-role credentials only server-side and enforce Firebase owner identity before file operations.

`provision-firebase-role` accepts only `{}` and sets the fixed low-privilege `role=authenticated` Firebase custom claim for the UID obtained from the verified token. It preserves existing claims, bounds Firebase's custom-claim JSON size and never accepts a caller-supplied UID or role. The local `supabase/config.toml` intentionally uses `demo-driveverse` for emulator tokens. The hosted third-party integration is enabled for `driveverse-2bc26`; no end-to-end gateway/runtime request was made because no functions are deployed and there was no live token verification.

## Functions

| Function | Purpose and controls |
|---|---|
| `provision-firebase-role` | Verified self-only Firebase claim assignment through trusted service-account OAuth; fixed request body. |
| `private-storage` | Bounded signature-checked upload, owner-hash object paths, short-lived (120 s) signed download and owner-only delete. |
| `route-provider` | Validated directions, Pelias geocoding/reverse geocoding and OpenPOIService proxy; server-only ORS key, account/user daily and per-minute limits, bounded response, timeouts and short-lived in-memory cache. Missing quota config returns 503. |
| `test-notification` | Development UID allowlist, `{}` test-send and `{"validate_only":true}` validation-only request bodies, five-per-ten-minute limit, only the caller's own Android tokens read under RTDB rules, trusted Firebase database host validation, and a fixed `MILESTONE` payload. The service account is used for Firebase account-state lookup and FCM, never to read RTDB. Validation errors expose sanitized FCM codes and field paths without tokens or credentials. |

Errors are structured JSON with generated request IDs. Request and provider response bodies are bounded; the code emits no token, coordinate, file or secret logs. Automatic provider retries are not performed. Route cache entries store a SHA-256 request key and result in a bounded per-worker memory map, with 5-minute direction, 10-minute geocode and 15-minute POI TTLs. The cache is opportunistic; worker recycling clears it. Rate limits are still enforced on cache hits.

## Storage migration

The Phase 04 SQL migration configures only the private profile-photo bucket:

| Bucket | Maximum | Accepted MIME types |
|---|---:|---|
| `profile-photos` | 2 MiB | JPEG, PNG, WebP |

Uploads validate declared MIME plus file signatures and use random object IDs under `profile_photo/<SHA-256 Firebase UID>/`. No permissive direct-client policy is added; a restrictive policy denies direct anon/authenticated access for `profile-photos`. Convoy sharing is not implemented. Signed downloads expire after 120 seconds. The hosted project already contains four other private, empty buckets for future features; this Phase 04 migration and function leave them unchanged. The profile-photo bucket's existing maximum and MIME allowlist will be narrowed to the values above when the migration is explicitly approved.

The shared `api_rate_limit_events` migration stores only SHA-256 subject identifiers, scopes and request timestamps and enables RLS. No client or service role has direct table grants after the final ACL migration; `service_role` can execute only the atomic SECURITY DEFINER RPC, which runs with its owner privileges. Advisory transaction locks serialize each subject/scope pair. Events older than 24 hours are pruned during limiter calls. Daily and per-minute windows remain supported for existing shared Edge infrastructure; no route-provider or test-notification function is deployed in Phase 04. Revised pgTAP passed 25/25 locally. No scheduled maintenance or live quota monitoring is configured.

## Local configuration and tests

The root `.env` is not automatically loaded. For local function serving, copy `supabase/.env.example` to `supabase/functions/.env` or pass that path explicitly with `--env-file`. `FIREBASE_SERVICE_ACCOUNT_JSON`, `OPENROUTESERVICE_API_KEY`, `FIREBASE_DEV_UIDS`, and daily caps are custom server values; they must never be committed or passed into Android. Supabase provides `SUPABASE_URL` and server credentials to its local/hosted Edge Function runtime. The current code reads `SUPABASE_SERVICE_ROLE_KEY` only in the shared server helper. Android may contain only the Supabase URL, project ref, and publishable key.

Run Deno unit tests from `supabase/`:

```powershell
deno task test
```

Run SQL policy tests against local Supabase after starting the local stack. Do not reset a database that may contain data:

```powershell
supabase start
supabase test db
```

Deno unit tests do not contact production services. On 2026-12-12, `deno task test` passed 38/38 and `deno check` passed for `private-storage` and `provision-firebase-role`. Revised local pgTAP passed 25/25 with Supabase CLI 3.5.0; no database reset or volume deletion was performed. See `deployment/PREREQUISITES.md` for remaining gates.

## Free-tier limits and deployment gate

Keep the exact development project on Supabase Free with no payment method/billing. Current published Free limits include 500 MB database per project, 1 GB file storage, bounded egress and function invocations, and inactivity pausing; verify current pricing/limits before live use. Do not deploy until the project ref/owner/Free plan are confirmed, existing schema and bucket names are inspected, all local tests pass, and migration effects are reviewed. Phase 04 reuses the existing owner-checked private-storage function only for profile photos; profile/preferences/contacts remain local Room data, with no new Supabase table or API deployment.
