# Phase 03 API Specification

This is a local Edge Function contract, not a deployed/public API. Every function receives `Authorization: Bearer <Firebase ID token>` and checks it in function code because Supabase gateway JWT verification is disabled for these Firebase tokens. Responses are bounded JSON, include a generated `X-Request-ID`, and use no-store caching headers.

## `POST /functions/v1/provision-firebase-role`

- Body must be exactly `{}` (up to 1 KiB); caller cannot supply UID or role.
- Verifies the Firebase token, looks up the matching Firebase UID using server credentials, and sets only the low-privilege custom claim `role=authenticated` while preserving bounded existing claims.
- Returns `{ "ready": true }` or a generic authorization/configuration error. Sign-in is not failed when optional Supabase provisioning is unavailable.

## `POST /functions/v1/private-storage?kind=<kind>`

- Phase 04 supports only `profile_photo`; future vehicle, trip-memory and voice-message storage kinds are not exposed.
- Raw binary body; maximum bytes and MIME/signature validation follow the private bucket table in `SUPABASE_INTEGRATION.md`.
- Returns a random owner-hash path. The path contains no Firebase UID.

## `GET|DELETE /functions/v1/private-storage?kind=<kind>&path=<owned-path>`

- The function derives the caller's owner hash and accepts only a matching object path in the same kind.
- GET returns a 120-second signed URL. DELETE removes the owned object.
- Other users' and guessed paths return not found. No convoy-wide access exists.

## `POST /functions/v1/route-provider`

Accepted operations:

| `operation` | Required JSON fields | Upstream |
|---|---|---|
| `directions` | `coordinates`: 2–10 `[longitude, latitude]` pairs | `api.heigit.org/openrouteservice/v2/directions/{profile}/geojson` (currently `driving-car`) |
| `geocoding` | `text`: trimmed non-empty string, max 200 chars | `api.heigit.org/pelias/v1/search` |
| `reverse_geocoding` | `coordinate`: one `[longitude, latitude]` pair | `api.heigit.org/pelias/v1/reverse` |
| `places` | `coordinate`, 1–7 category keys, `radiusMeters` 100–2,000 | `api.heigit.org/openpoiservice/v0/pois` |

Allowed POI keys and OpenPOIService category IDs:

| Key | Category IDs |
|---|---|
| `fuel` | 596 |
| `ev_charging` | 593, 594 |
| `restaurant` | 570 |
| `restroom` | 179 |
| `hotel` | 108 |
| `hospital` | 206 |
| `mechanic` | 590 |

The client/API reject malformed ranges, duplicate/unknown categories, oversized requests and radii beyond the provider's 2 km limit. Provider API keys stay in server-side secrets. No straight-line distance fallback is returned.

## Limits and failure behavior

The function requires explicit `ORS_DIRECTIONS_DAILY_LIMIT`, `ORS_GEOCODING_DAILY_LIMIT` and `ORS_POI_DAILY_LIMIT` values no higher than the free Standard plan maxima; unset or invalid values disable provider calls with 503. It also enforces current per-minute ceilings: directions 40, geocoding/reverse geocoding combined 100, POIs 60; per-user caps are lower. Limits are shared across app users under the single server API key. Provider 403/429 become quota errors, invalid input becomes 400, missing configuration 503, timeouts 504, other upstream errors 502/503. No automatic retry occurs.

Successful route/geocode/POI responses use a bounded process-memory cache (directions 5 minutes, geocoding 10 minutes, POIs 15 minutes). It is opportunistic and cleared on worker recycle. Rate limits still apply to cache hits; no request coordinates/search text are persisted in Supabase cache tables. Cache retention and returned provider content remain subject to current provider terms and attribution.

## Test-only FCM

`POST /functions/v1/test-notification` accepts `{}` to send the fixed low-priority milestone data message, or `{"validate_only":true}` to validate the server-selected Android registrations without delivering a message. The flag follows the FCM HTTP v1 [`projects.messages.send` request schema](https://firebase.google.com/docs/reference/fcm/rest/v1/projects.messages.send). The server requires the verified Firebase UID in `FIREBASE_DEV_UIDS`, rate limits to 5/10 minutes, and reads only that UID's Android tokens through Firebase rules. Client-supplied token, UID, device key, message, recipient, title, and body fields are rejected. Validation returns counts and sanitized FCM diagnostics; it never returns a registration token. FCM validation success is not delivery proof. An FCM HTTP 400/`INVALID_ARGUMENT` can indicate either invalid request fields or an FCM-specific token problem; the `google.rpc.BadRequest` and `google.firebase.fcm.v1.FcmError` detail types distinguish those cases ([FCM error codes](https://firebase.google.com/docs/cloud-messaging/error-codes)).

## Out of scope

There are no endpoints for registration screens, profiles, convoy joining, leader changes, trips, tracking, SOS, chat, expenses or account deletion. Do not treat the API foundation as those implemented features.

## Phase 05 local vehicle boundary

VEH-001–VEH-004 M1 adds no HTTP, Firebase RTDB or Supabase vehicle API. Vehicle/profile/initial-odometer CRUD is through the Android domain repository backed by UID-scoped Room. Existing profile-photo storage calls are unrelated. No file upload contract exists for vehicle documents; later approved document support is local-only. Do not add API paths while implementing M1.

## Phase 04 local account boundary

Phase 04 keeps the approved profile, preferences and emergency contacts in UID-owned Android Room tables; it adds no profile CRUD or account-deletion Edge Function and no Supabase profile table. Registration, login, verification and password reset are Firebase Authentication client SDK operations. Profile-photo upload/download/deletion reuses the existing `private-storage` contract above. Account deletion removes only the known photo object and the caller's device-token registration before deleting the Firebase identity and local UID-owned rows. See [USER_AUTHENTICATION_AND_PROFILE.md](USER_AUTHENTICATION_AND_PROFILE.md) for the lifecycle and partial-failure contract. No remote API deployment is authorized.
