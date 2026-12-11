# Supabase Phase 03 Integration

Status: Edge Function source and local SQL migration are present. `deno task test` passed 26/26 and the local Supabase stack's pgTAP plan passed all 13 assertions. Supabase CLI 3.5.0 started the local stack; all ten project containers reported `Up`, and all four Functions served with the explicit env file. A zero-row local PostgREST query of the rate-limit table returned 200. Current remote DNS failure prevented refreshing hosted PostgREST connectivity; an earlier same-day probe returned `PGRST205 relation_missing`, so the Phase 03 migration remains undeployed remotely. Supabase Free was last confirmed read-only earlier on 2026-12-09. Local platform URL and service credentials are supplied, but the configured Firebase service-account JSON is empty. No remote function, migration, bucket, secret, or notification was deployed.

## Identity boundary

Firebase is the only identity provider. Android sends its current Firebase ID token as a Bearer token to each protected Edge Function. `verify_jwt=false` is configured for these functions because Supabase's gateway cannot validate this Firebase token as a Supabase JWT; every handler replaces that check by verifying RS256 signature against Google's secure-token JWK set and checking `kid`, issuer, audience/project, expiry, issue/auth times and UID. Invalid, expired and foreign-project tokens fail closed. The verified identity carries the original ID token only in function memory; the development notification sender uses it with RTDB rules to read the caller's own token path. Keys are cached according to the JWK response's cache-control max-age. Revocation is not checked online; Firebase tokens can remain usable until expiry (normally no more than one hour).

Supabase direct Storage/database access is not used. All five private buckets are blocked for `anon` and `authenticated` clients by a restrictive Storage policy. Edge Functions use service-role credentials only server-side and enforce Firebase owner identity before file operations.

`provision-firebase-role` accepts only `{}` and sets the fixed low-privilege `role=authenticated` Firebase custom claim for the UID obtained from the verified token. It preserves existing claims, bounds Firebase's custom-claim JSON size and never accepts a caller-supplied UID or role. The Supabase third-party Firebase project ID is the local `demo-driveverse` emulator alias; replace it only after the confirmed development project is known.

## Functions

| Function | Purpose and controls |
|---|---|
| `provision-firebase-role` | Verified self-only Firebase claim assignment through trusted service-account OAuth; fixed request body. |
| `private-storage` | Bounded signature-checked upload, owner-hash object paths, short-lived (120 s) signed download and owner-only delete. |
| `route-provider` | Validated directions, Pelias geocoding/reverse geocoding and OpenPOIService proxy; server-only ORS key, account/user daily and per-minute limits, bounded response, timeouts and short-lived in-memory cache. Missing quota config returns 503. |
| `test-notification` | Development UID allowlist, `{}` test-send and `{"validate_only":true}` validation-only request bodies, five-per-ten-minute limit, only the caller's own Android tokens read under RTDB rules, trusted Firebase database host validation, and a fixed `MILESTONE` payload. The service account is used only for FCM. Validation errors expose sanitized FCM codes and field paths without tokens or credentials. |

Errors are structured JSON with generated request IDs. Request and provider response bodies are bounded; the code emits no token, coordinate, file or secret logs. Automatic provider retries are not performed. Route cache entries store a SHA-256 request key and result in a bounded per-worker memory map, with 5-minute direction, 10-minute geocode and 15-minute POI TTLs. The cache is opportunistic; worker recycling clears it. Rate limits are still enforced on cache hits.

## Storage migration

The SQL migration creates five private buckets with exact maximum sizes and MIME allowlists:

| Bucket | Maximum | Accepted MIME types |
|---|---:|---|
| `profile-photos` | 2 MiB | JPEG, PNG, WebP |
| `vehicle-documents` | 5 MiB | PDF, JPEG, PNG, WebP |
| `vehicle-images` | 3 MiB | JPEG, PNG, WebP |
| `trip-memories` | 3 MiB | JPEG, PNG, WebP |
| `voice-messages` | 2 MiB | AAC, MP4 audio, MPEG, OGG, WAV |

Uploads validate declared MIME plus simple file signatures and use random object IDs under `kind/<SHA-256 Firebase UID>/`. No direct client policy is added; convoy sharing is not implemented. Signed downloads expire after 120 seconds. Supabase Free storage, database and egress limits apply; projects may pause after inactivity. The migration uses `ON CONFLICT` to update the five named bucket settings, so inspect a confirmed target project for name collisions before deployment.

The `api_rate_limit_events` table stores only SHA-256 subject identifiers, scopes and request timestamps; RLS is enabled, client privileges are revoked, and the atomic RPC is executable only by `service_role`. Advisory transaction locks serialize each subject/scope pair. Events older than 24 hours are pruned during limiter calls. Daily and per-minute limits use rolling windows. The 13 pgTAP assertions passed against the local stack; no scheduled maintenance or live quota monitoring is configured.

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

Deno unit tests do not contact production services. The current suite passes 26/26; local `supabase test db` exited successfully with the 13-assertion pgTAP plan. The local Functions served using the explicit env file. No database reset or volume deletion was performed in the current verification. See `deployment/PREREQUISITES.md` for remaining remote gates.

## Free-tier limits and deployment gate

Keep the exact development project on Supabase Free with no payment method/billing. Current published Free limits include 500 MB database per project, 1 GB file storage, bounded egress and function invocations, and inactivity pausing; verify current pricing/limits before live use. Do not deploy until the project ref/owner/Free plan are confirmed, existing schema and bucket names are inspected, all local tests pass, and migration effects are reviewed. Phase 03 does not authorize Phase 04 business operations or a live deployment to an unconfirmed project.
