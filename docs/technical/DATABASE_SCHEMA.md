# Data Model and Phase 03–04 Infrastructure Schema

Phase 05 M4 retains Room v5. Statistics and history are calculated from owner-scoped source rows in a transaction. No aggregate tables or migration are added.

Hosted Supabase project `ncxjwirolzxdegvbywxv` is active, but the reviewed Phase 04 migrations are not deployed. Business paths below remain conceptual; do not enable them until membership/leader authorization and emulator tests are implemented.

## Implemented local infrastructure paths

| Store/path | Shape | Access and validation | Status |
|---|---|---|---|
| RTDB `/deviceTokens/{uid}/{deviceKey}` | `{token:string, platform:"android", updatedAt:number}` | Only authenticated `uid` matching path can read/write; exactly three fields; bounded token; Android platform; timestamp no more than one day old and not future. Client also checks current auth UID. | Rules and emulator tests added; live deployment pending. |
| Supabase `storage.buckets` | Phase 04 configures only `profile-photos`: private, 2 MiB, JPEG/PNG/WebP. Four existing private buckets remain untouched. | Restrictive policy blocks direct anon/authenticated access to profile photos; Edge Function derives an owner-hash path from verified Firebase UID. | Local migration and 25 pgTAP assertions pass; hosted migration pending approval. |
| Supabase `public.api_rate_limit_events` | `event_id`, `subject_hash`, `scope`, `requested_at` | RLS enabled; no direct client/service_role table grants; service_role-only SECURITY DEFINER RPC; subject is SHA-256 hashed; per-subject/scope advisory lock; rolling windows; events older than 24 hours pruned during limiter calls. | Shared infrastructure migration; local migration and pgTAP pass; not deployed remotely. |
| Supabase event trigger `ensure_rls` / `public.rls_auto_enable()` | Enabled `ddl_command_end` trigger for public table creation; no business data. | Hosted helper is `SECURITY DEFINER`, owned by `postgres`, `search_path=pg_catalog`; proposed migration revokes direct EXECUTE from PUBLIC/client/service roles while preserving owner-trigger execution. Function logs but swallows activation errors. | Hosted ACL warnings remain until approved migration applies; local pgTAP recreates the hosted definition transactionally and verifies RLS activation and role denials. |

The only Realtime Database data path available in Phase 03 is device-token infrastructure. No profile, vehicle, trip, member, location, milestone, message or emergency path is open. Current location is not collected by this integration.

## Phase 04 Android Room account schema

Room migration `1 -> 2` adds the following local-only tables. No Supabase profile table or remote migration is required because the approved profile authority is Room.

| Table | Primary key / fields | Ownership and constraints | Retention |
|---|---|---|---|
| `user_profiles` | `owner_uid` PK, `display_name`, optional `profile_photo_path`, `created_at_ms`, `updated_at_ms` | Firebase UID is derived from the active session; UID length 1–128; name 1–60; private-storage path at most 512 chars; timestamps monotonic. | Removed during account deletion. |
| `notification_preferences` | `(owner_uid, category)` PK, `enabled`, `updated_at_ms` | FK to `user_profiles` with cascade; category allowlist matches `NotificationCategory`; default disabled. | Removed with profile. |
| `privacy_preferences` | `owner_uid` PK, `share_profile_in_trips`, `location_sharing_default`, `updated_at_ms` | FK to profile with cascade; booleans constrained to 0/1 and default false. Location default does not constitute trip consent. | Removed with profile. |
| `emergency_contacts` | `(owner_uid, contact_id)` PK, bounded name/phone/relationship, position, timestamps | FK to profile with cascade; indexed by `(owner_uid, position)`; max five contacts per owner; phone is normalized to 7–15 digits with optional leading `+`. | Device-local; removed with profile. |
| `account_deletion_jobs` | `owner_uid` PK, optional photo path, phase, request timestamp | Intentionally no profile FK so a minimal retry record can survive account-row cleanup; allowed phases are `CLEANUP_PENDING`, `AUTH_DELETE_PENDING`, `IDENTITY_DELETED`. | Deleted after local account cleanup completes. |

The app scopes every account repository query/write to `AuthRepository.currentUser().uid`; no UI method accepts an owner UID. Emergency contacts and profile/settings are not synchronized, exported or placed in RTDB. The profile photo path references the existing private Supabase `profile-photos` bucket through the authenticated Edge Function only. Android contains no service-role key. Migration test source is in `android/app/src/androidTest/java/com/driveverse/app/UserAccountMigrationTest.kt`; execution status is tracked in `docs/development/PROGRESS.md`.

## Phase 05 approved local vehicle schema (M1 only for VEH-001–VEH-004)

This approved plan is not evidence of implementation. M1 adds Room v3 via a non-destructive 2→3 migration and retains the registered 1→2 migration. No Firebase RTDB/Supabase vehicle path, Firebase Storage, cross-device sync, backup, or export/restore is introduced.

| Table | Required fields | Optional fields | Keys, validation and lifecycle |
|---|---|---|---|
| `vehicles` | `vehicle_id` opaque ID, `owner_uid`, `vehicle_type` (`CAR`/`MOTORCYCLE`), `nickname` 1–60 trimmed chars, `created_at_ms`, `updated_at_ms` | manufacturer/model/variant 1–80; year 1885–current local year; registration number ≤32 printable chars; fuel enum; engine cc 1–20,000; tank capacity >0 and ≤500 applicable units; purchase date; colour 1–40; car-only transmission enum; registration/expiry, insurance provider ≤100, policy number ≤64, insurance start/expiry | PK `vehicle_id`; unique `(owner_uid,vehicle_id)` for composite owner FK; index `(owner_uid,updated_at_ms)`; FK `owner_uid → user_profiles.owner_uid ON DELETE CASCADE`; nicknames deliberately non-unique. All profile fields except type/nickname are nullable. Date pairs cannot be reversed when both exist; expired dates are allowed. EV capacity/engine fields are not applicable. |
| `odometer_readings` | opaque `reading_id`, `owner_uid`, `vehicle_id`, `reading_tenths_km` (0–99,999,999), `recorded_at_ms`, `source` (`INITIAL` in M1) | none in M1 | FK `(owner_uid,vehicle_id) → vehicles(owner_uid,vehicle_id) ON DELETE CASCADE`; indexes `(owner_uid,vehicle_id,recorded_at_ms,reading_id)`; unique initial-source constraint per vehicle; no duplicated odometer in `vehicles`. Initial vehicle plus reading insert is transactional. |

Room DAO and repository operations always include active Auth UID, derive it internally, and never accept it from route/form input. Vehicle ID lookup is `owner_uid AND vehicle_id`; foreign keys and repository checks enforce owner consistency. Profile deletion in the existing account-deletion transaction cascades only that UID's vehicles/readings while the Phase 04 deletion job/receipt/recovery remains intact. Sign-out retains rows but exposes none until the same UID authenticates; another account's UI/cache must be cleared. Local vehicle data remains available offline in an authenticated session. Vehicle deletion cascades readings. Account deletion cleanup begins in M1 and is extended as later approved milestones add child records/files.

The current odometer display is derived from the latest canonical reading; M1 adds only initial-value persistence and no full history UI. Validate input at domain and database boundaries. Measurements are stored as integer tenths of kilometres where appropriate to avoid binary precision drift; fuel/service/expense/document tables are not part of M1.

## Vehicle security and configuration boundary

### M2 local schema — Room v4

The non-destructive v3→v4 migration rebuilds `odometer_readings` to allow INITIAL, STANDALONE and FUEL sources and preserves existing rows. The owner/vehicle/timestamp key is unique. A second unique owner/vehicle/reading key supports the fuel relationship. The v1→v2→v3→v4 migration chain remains registered without destructive fallback.

| Table | Fields and relationships |
|---|---|
| `vehicle_documents` | Opaque document ID, owner UID, vehicle ID, category, display name, MIME, byte size, READY/DELETING state and creation time. Composite owner/vehicle FK cascades on vehicle deletion. Files are derived from opaque IDs and a hashed owner directory. |
| `fuel_logs` | Opaque log ID, owner UID, vehicle ID, refuelling time, fuel type, unit, quantity in thousandths, cost in currency minor units, ISO currency, full indicator, optional reading ID, station and notes. Unique owner/vehicle/time and owner/vehicle/reading indexes. The composite vehicle FK cascades. The canonical reading FK is immediate, and fuel edits unlink and relink the reading in one transaction. |
| `odometer_readings` | Reading ID, owner UID, vehicle ID, tenths of km, recorded time and source. A matching time and value reuses the canonical reading. A fuel-only reading is removed when its source is removed; INITIAL and standalone readings are retained. Linked readings cannot be edited or deleted directly. |
| `vehicle_deletion_jobs` | Owner UID and vehicle ID form the primary key and composite vehicle FK. A confirmed deletion records a job before unlinking files. The next authenticated garage load resumes the job; deleting the vehicle cascades the job. |

Current odometer and mileage are derived from source rows. Fuel edits and deletion, including changes to linked readings, run in a Room transaction. Schema exports are in `android/app/schemas`.

No Firebase rule/configuration update is required: existing RTDB rules remain default-deny for business data. No Storage bucket or Supabase integration is used for vehicles/documents. Existing profile-photo private storage remains unrelated. Future local document files are app-private and unencrypted at the app layer by approval; sandboxing/OS protection has limits on rooted/compromised or unlocked devices, and flash deletion is not guaranteed physical erasure. Backup remains disabled. See [Phase 05 design](PHASE_05_VEHICLE_MANAGEMENT.md) for complete fields, lifecycle and later entities.

### M3 local schema — Room v5

The non-destructive v4→v5 migration adds optional `puc_number`, `puc_issue_date` and `puc_expiry_date` to vehicles. It rebuilds canonical readings to admit `SERVICE` and preserves fuel links, documents and account data. Existing insurance expiries seed owner-scoped reminders. The v1→v2→v3→v4→v5 chain remains registered without destructive fallback.

| Table | Fields and relationships |
|---|---|
| `service_records` | Service ID, owner/vehicle, local date, category, optional description, centre, canonical reading, next date/odometer and notes. Composite vehicle FK cascades. Reading FK is immediate and owner-scoped. |
| `maintenance_expenses` | Expense ID, owner/vehicle, date, category, description, positive integer currency minor units, ISO currency, optional service ID and notes. A unique owner/vehicle/service index permits one linked expense per service. Deleting a service unlinks and retains the expense. |
| `vehicle_reminders` | Reminder ID, owner/vehicle, kind, schedule key, optional local date and tenths of km, status, revision and optional source service. The owner/vehicle/kind/key index separates service categories and expiry types. |
| `reminder_deliveries` | Owner/vehicle/reminder/revision/offset primary key and delivery time. Composite reminder FK cascades. Changes invalidate previous delivery rows. |

Service and expense changes and schedule updates are transactional. Source-owned readings are released only when no other source needs them. Vehicle and confirmed account deletion cascade only the affected owner’s rows. The exported v5 schema is in `android/app/schemas`.

## Future business model

| Entity | Candidate authority | Required fields/types | Owner/access | Validation and retention |
|---|---|---|---|---|
| Profile/preferences | Room; Auth UID identity | uid:string, displayName:string, preferences:object | User's own | Implemented for Phase 04; cross-device sync is not provided. |
| Vehicle | Room | vehicleId:string, ownerUid:string, type:enum, specs:object, odometer:int | Owner only | Range checks; local unless shared |
| Vehicle document | App-private file | docId, vehicleId, uri, type, expiry:date? | Owner only | Local default; user delete |
| Trip/itinerary | Room; RTDB if shared | tripId, ownerUid, leaderUid, state:enum, endpoints, waypoints:list | Members; leader transitions | Bounded; client cannot assign leader |
| Membership | RTDB | uid, role:enum, joinedAt:epoch, readiness:enum | Member-specific | Auth UID match; no self-promotion |
| Current location | RTDB ephemeral | lat/lon:double, accuracyM:double, recordedAt:epoch, consentVersion:string | Own UID writes; trip members read | Bounds; delete on stop, 24h safety bound |
| Milestone/pit stop | Room; RTDB if shared | id, tripId, title, target?, state, createdBy | Leader config/member progress | Bounded, idempotent |
| Message/signaling | RTDB if enabled | id, senderUid, text?, clientEventId, createdAt, ackState? | Trip members | Size-bounded; signaling session-scoped |
| Emergency | Local/minimal RTDB | id, initiatorUid, type, state, timestamp, location? | Initiator/member | Consent; best effort |
| Expense/settlement | Room; RTDB optional | id, amountMinor:int, currency, payerUid, shares:list, eventId | Member-scoped | Shares sum; deduplicate |
| Memory/achievement | Room/files | id, tripId?, text?, uri?, metric? | User | Local; explicit export/delete |
| Sync operation | Room | operationId, accountUid, entityId, version, createdAt, idempotencyKey | Current account | Stable ID; bounded retries; discard stale GPS |

Use opaque stable IDs, bounded fields and validated timestamps. Candidate RTDB paths: `/trips/{tripId}/meta/{field}`, `/trips/{tripId}/members/{uid}/{field}`, `/trips/{tripId}/locations/{uid}/current` and corresponding milestones, pitStops, messages and emergencies. These remain locked. Before enabling any path, validate membership/UID/fields/leader transitions, avoid root reads and unbounded collections, and add positive/negative emulator tests. Supabase private buckets and the rate-limit migration are defined locally, but no live schema or resource is configured. Choose one authority per entity.

## Shared field conventions

- Required identifiers are stable opaque strings. Optional values are absent rather than represented by ambiguous empty values; defaults must be explicit in the final schema.
- Relationships use owner UID, trip ID, vehicle ID and member UID. A client-created relationship never grants authorization by itself.
- Money uses integer minor units plus ISO currency. Coordinates and measurements are finite, range-checked numbers. Timestamps are epoch values with clock-skew handling.
- Index only fields needed by scoped queries (owner UID, trip ID, state, timestamp). Do not attach listeners at the database root.
- Before implementation, finalize every field's required/optional status, default, maximum length, JSON shape, relationship, index, permission, retention, migration and rules expression. Emulator tests must prove both allowed and denied cases.

## Illustrative entity examples

These examples are synthetic and omit optional fields where not needed:

~~~json
{
  "profile": {"uid": "u1", "displayName": "Sample"},
  "vehicle": {"vehicleId": "v1", "ownerUid": "u1", "type": "car", "odometer": 0},
  "vehicleDocument": {"docId": "d1", "vehicleId": "v1", "type": "insurance"},
  "trip": {"tripId": "t1", "ownerUid": "u1", "leaderUid": "u1", "state": "draft", "waypoints": []},
  "membership": {"uid": "u2", "role": "member", "readiness": "unknown"},
  "currentLocation": {"lat": 0.0, "lon": 0.0, "accuracyM": 10.0, "recordedAt": 0},
  "milestone": {"id": "m1", "tripId": "t1", "state": "pending"},
  "message": {"id": "msg1", "senderUid": "u1", "clientEventId": "e1", "createdAt": 0},
  "emergency": {"id": "s1", "initiatorUid": "u1", "state": "open"},
  "expense": {"id": "x1", "amountMinor": 1250, "currency": "INR", "payerUid": "u1", "shares": []},
  "memory": {"id": "mem1", "tripId": "t1", "text": "Sample note"},
  "syncOperation": {"operationId": "op1", "accountUid": "u1", "entityId": "x1", "version": 1, "status": "pending"}
}
~~~

Illustrations do not define final defaults, authorization or deployed JSON paths; confirm each during the authorized schema/rules phase.

## Illustrative examples

These examples contain no user data and are not deployable rules/schema:

    {"vehicleId":"v1","ownerUid":"u1","type":"car","odometer":0}
    {"tripId":"t1","ownerUid":"u1","state":"draft","waypoints":[]}
    {"uid":"u2","role":"member","readiness":"unknown"}
    {"lat":0.0,"lon":0.0,"accuracyM":10.0,"recordedAt":0,"consentVersion":"v1"}
    {"id":"x1","amountMinor":0,"currency":"INR","payerUid":"u1","shares":[]}
