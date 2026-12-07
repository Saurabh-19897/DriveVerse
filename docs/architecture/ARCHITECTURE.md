# System Architecture

**Status:** Approved target architecture; Phase 02 app foundation is in progress. No cloud resource or provider integration has been configured.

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
 App -. future, approved .-> Edge[Supabase Edge Functions]
 Edge --> Store[Supabase private Storage]
~~~
Firebase Spark and Supabase Free are approved for their roadmap phases. Supabase Edge Functions and private Storage are approved trusted-service components, but no resources are configured or deployed in Phase 02. OpenRouteService remains subject to free quota, key/privacy review, and manual fallback. No Firebase Cloud Functions, Firebase Cloud Storage, paid Maps, paid hosting, or billing.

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
Room is authoritative for local-only data; RTDB only for deliberately shared trip state. Avoid dual writes without one authority. Firebase Auth identifies users, but rules independently validate authenticated trip membership, ownership and leader authority on every operation. Approved Supabase functions must verify Firebase token signature, issuer, audience and expiry, then check membership. FCM is no-cost but best effort.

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
Files remain local by default; Firebase Cloud Storage is prohibited. Supabase private Storage is approved for later authorized phases and remains unconfigured.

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
