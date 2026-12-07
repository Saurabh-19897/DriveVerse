# User Flows

Proposed flows only. Any demonstration uses clearly simulated locations/events.

## Onboarding
~~~mermaid
flowchart TD
 A[Launch] --> B{First use?}
 B -- Yes --> C[Explain privacy and consent]
 B -- No --> D[Sign in or create account]
 C --> D
 D --> E[Home]
~~~

## Vehicle creation
~~~mermaid
flowchart TD
 A[Vehicles] --> B[Add vehicle] --> C[Validate details] --> D[Save locally]
 D --> E{Add document?}
 E -- Yes --> F[Select private local file] --> G[Vehicle summary]
 E -- No --> G
~~~

## Trip planning and convoy join
~~~mermaid
flowchart TD
 A[Create trip] --> B[Enter endpoints and waypoints]
 B --> C{Route service available?}
 C -- Yes --> D[Show sourced estimate]
 C -- No --> E[Manual route; no ETA claim]
 D --> F[Save trip]
 E --> F
 F --> G[Create invitation] --> H[Member authenticates and previews]
 H --> I{Rules authorize membership?}
 I -- Yes --> J[Join]
 I -- No --> K[Deny safely]
~~~

## Tracking, pit stops and communication
~~~mermaid
flowchart TD
 A[Active trip] --> B[Explain location audience and duration]
 B --> C{Consent and OS permission?}
 C -- No --> D[Local/manual mode]
 C -- Yes --> E[Share bounded current location]
 E --> F[Show freshness]
 F --> G{Leave, complete, revoke, sign out?}
 G -- Yes --> H[Stop updates and detach listener]
 G -- No --> E
 P[Nearby places] --> Q{Provider/quota available?}
 Q -- Yes --> R[Show sourced results]
 Q -- No --> S[Manual stop entry]
 T[Push-to-talk] --> U{Peer connected?}
 U -- Yes --> V[Show active speaker]
 U -- No --> W[Show disconnected; use text fallback]
~~~

## SOS, expenses and completion
~~~mermaid
flowchart TD
 A[SOS] --> B[Explain best effort] --> C[User confirms] --> D[Offer call and consent-based location]
 E[Record expense] --> F[Validate amount, currency and split]
 F --> G[Persist locally] --> H[Reconcile when available]
 H --> I[Show balances] --> J[Complete trip]
 J --> K[Stop location and show summary]
~~~
