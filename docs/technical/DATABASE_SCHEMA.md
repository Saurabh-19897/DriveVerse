# Data Model and Phase 03 Infrastructure Schema

No live cloud database is configured. Phase 03 adds local Firebase rules and a Supabase migration. Business paths below remain conceptual; do not enable them until membership/leader authorization and emulator tests are implemented.

## Implemented local infrastructure paths

| Store/path | Shape | Access and validation | Status |
|---|---|---|---|
| RTDB `/deviceTokens/{uid}/{deviceKey}` | `{token:string, platform:"android", updatedAt:number}` | Only authenticated `uid` matching path can read/write; exactly three fields; bounded token; Android platform; timestamp no more than one day old and not future. Client also checks current auth UID. | Rules and emulator tests added; live deployment pending. |
| Supabase `storage.buckets` | Five private buckets: profile photos, vehicle docs/images, trip memories, voice messages | Direct `anon`/`authenticated` access blocked by a restrictive `storage.objects` policy; Edge Function verifies owner-hash path. | Local migration added; no live buckets. |
| Supabase `public.api_rate_limit_events` | `event_id`, `subject_hash`, `scope`, `requested_at` | RLS enabled; client privileges revoked; service-role-only atomic RPC; subject is SHA-256 hashed; per-subject/scope advisory lock; rolling windows; events older than 24 hours pruned during limiter calls. | Local migration added; 13 pgTAP assertions pending execution. |

The only Realtime Database data path available in Phase 03 is device-token infrastructure. No profile, vehicle, trip, member, location, milestone, message or emergency path is open. Current location is not collected by this integration.

## Future business model (not implemented)

| Entity | Candidate authority | Required fields/types | Owner/access | Validation and retention |
|---|---|---|---|---|
| Profile/preferences | Room; Auth UID identity | uid:string, displayName:string, preferences:object | User's own | Bounded strings; delete on account removal |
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
