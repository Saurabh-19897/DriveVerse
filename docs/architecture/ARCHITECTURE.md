# System Architecture

**Status:** Phase 02 Android foundation is present. Phase 03 Android/Firebase/Supabase/provider integration is implemented and locally tested; the Supabase SQL suite and live cloud verification remain pending. No live cloud resource has been linked or deployed.

## System context
~~~mermaid
flowchart LR
 User --> App[Android Compose / MVVM]
 App --> Local[Room / DataStore / private files]
 App --> Auth[Firebase Authentication]
 App --> RTDB[Firebase RTDB Spark and strict rules]
 App --> FCM[FCM best effort]
 App --> Maps[MapLibre / OpenFreeMap / OSM]
 App -. optional .-> ORS[OpenRouteService]
 App -. Firebase ID token .-> Edge[Supabase Edge Functions: local implementation only]
 Edge --> Store[Supabase private Storage]
~~~
Firebase Spark and Supabase Free are mandatory. Phase 03 adds local integration code and Firebase/Supabase emulator configuration; live projects, secrets, rules and migrations are not deployed. Android Firebase debug builds use the demo emulators by default. Live release access requires an explicit local opt-in and matching Firebase registration. OpenRouteService uses the current HeiGIT API endpoints through a trusted function, remains quota-bound, and has manual/no-route fallback. No Firebase Cloud Functions, Firebase Cloud Storage, paid Maps, paid hosting, or billing.

## Dependency architecture
~~~mermaid
flowchart TB
 UI[Compose UI] --> VM[ViewModels]
 VM --> UC[Domain use cases]
 UC --> RI[Repository interfaces]
 RI --> Repo[Repository adapters]
 Repo --> Local[Room / DataStore / files]
 Repo --> Cloud[Firebase adapters]
 Repo --> Provider[Map / route adapters]
 Platform[Location / permissions / notifications] --> RI
~~~
Dependencies point inward. Keep platform/provider SDK types out of domain.

## Data, identity, and failure
Room is authoritative for local-only data; RTDB only for deliberately shared trip state. Avoid dual writes without one authority. Firebase Auth identifies users, but rules independently validate authorization on every operation. Current RTDB grants only self-owned device-token operations; all trip paths remain locked. Supabase functions manually verify Firebase token signature, issuer, audience, expiry and UID because the gateway JWT check is disabled for Firebase token compatibility. Current protected operations are self-only or owner-hash scoped; no trip-membership operation is implemented. FCM is no-cost but best effort and token registration requires local notification preferences plus Android permission.

Location requires explicit per-trip consent; show sharing state and timestamp, stop on leave/completion/sign-out/permission loss/revocation, and remove ephemeral location. Never replay location as live after reconnect. Bound listeners/history, coalesce writes and detach listeners. Map service has no SLA; route and voice may fail. Never auto-upgrade.

## Authentication flow
~~~mermaid
sequenceDiagram
 participant U as User
 participant A as Android
 participant F as Firebase Auth
 participant R as RTDB rules
 U->>A: Sign in with approved provider
 A->>F: Authenticate
 F-->>A: Firebase identity token
 A->>R: Trip-scoped read or write
 R->>R: Check UID, membership, ownership and leader role
 R-->>A: Allow only permitted operation
~~~
Client-provided editable roles never grant authority; account switching isolates local caches.

## Notification flow
~~~mermaid
flowchart LR
 Event[Trip event] --> Policy[Authorization and preference checks]
 Policy --> FCM[FCM best-effort transport]
 FCM --> Device[Android notification handler]
 Device --> State[Refresh state and record acknowledgement]
 Event -. no trusted dispatch available .-> Local[Local notice or in-app status]
~~~
FCM transport does not prove display, delivery or reading. No notification is an emergency channel.

## Storage architecture
~~~mermaid
flowchart TB
 LocalData[Vehicles, personal expenses, drafts] --> Room[Room local authority]
 Prefs[Small preferences] --> DataStore[DataStore]
 Docs[Photos and documents] --> Private[App-private files]
 Shared[Opt-in trip and current location] --> RTDB[Firebase RTDB Spark]
 Optional[Approved cloud backup, future phase] -. opt-in and quota constrained .-> Supa[Supabase private bucket]
~~~
Files remain local by default; Firebase Cloud Storage is prohibited. A local Supabase migration defines private buckets and a restrictive no-direct-client policy. The authenticated Edge Function validates owner paths and returns short-lived signed downloads. No live bucket has been created.

## WebRTC lifecycle
~~~mermaid
sequenceDiagram
 participant A as Peer A
 participant S as Member-scoped signaling
 participant B as Peer B
 A->>S: Offer and ICE candidates
 S->>B: Forward authorized session data
 B-->>S: Answer and ICE candidates
 S-->>A: Return negotiation data
 A<->>B: Direct media if network permits
 A->>A: Stop, revoke mic and clear session state
~~~
WebRTC is approved for a later phase. STUN cannot guarantee connectivity; Coturn may be self-hosted only on infrastructure with no cost and no billing requirement, otherwise voice may fail. No relay or connectivity guarantee is assumed.

## Offline synchronization
~~~mermaid
flowchart LR
 UI[User action] --> Local[Persist in Room]
 Local --> Queue[Idempotent pending operation]
 Queue --> Net{Authenticated network and quota?}
 Net -- No --> Pending[Keep local; show pending state]
 Net -- Yes --> Remote[Submit to authorized repository]
 Remote --> Reconcile[Resolve version/conflict]
 Reconcile --> Done[Mark synchronized]
~~~
Presence/current location bypasses replay queues; stale location is discarded, never republished as live.

## Failure handling and scale
Treat authentication loss, permission denial, provider outage, RTDB quota exhaustion, paused Supabase, failed FCM and WebRTC disconnection as distinct states. Use capped backoff with jitter for transient failures, stop retrying permanent denials, and preserve local records. Scope listeners to trip/member, detach on navigation/lifecycle changes, bound history, coalesce GPS updates and cap payloads. Re-estimate quotas against observed workloads before expansion; paid scale-out needs renewed authorization.
