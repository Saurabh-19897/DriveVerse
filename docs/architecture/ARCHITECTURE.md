# System Architecture

**Status:** Proposed only. No app, cloud resource or provider integration exists.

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
 App -. proposed, unresolved .-> Edge[Supabase Edge Functions]
 Edge --> Store[Supabase private Storage]
~~~
Supabase and OpenRouteService are proposed, not provisioned. Supabase use conflicts with the no-separately-hosted-backend constraint and remains unapproved pending resolution. Manual/local fallback is required. No Firebase Cloud Functions, Firebase Cloud Storage, paid Maps or rented server.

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
Room is authoritative for local-only data; RTDB only for deliberately shared trip state. Avoid dual writes without one authority. Firebase Auth identifies users, but rules independently validate authenticated trip membership, ownership and leader authority on every operation. Proposed Supabase functions must verify Firebase token signature, issuer, audience and expiry, then check membership. FCM is no-cost but best effort.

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
 Optional[Cloud backup proposal] -. pending approval .-> Supa[Supabase private bucket]
~~~
Files remain local by default; Firebase Cloud Storage is prohibited. Supabase backup is unapproved.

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
This is a candidate only. STUN cannot guarantee connectivity and no free TURN relay is assumed.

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
