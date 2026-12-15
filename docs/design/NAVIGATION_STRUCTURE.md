# Navigation Structure

**Status:** Phase 02 five-tab navigation is retained. Phase 04 adds real Firebase account flows inside the Profile destination. The primary bottom destinations remain Home, Vehicles, Trips, Convoy, and Profile. Other functional modules remain reachable through nested destinations, dashboard shortcuts, or contextual navigation. Local screens remain usable signed out; no fake authentication is used.

## Top-level
Home; Vehicles; Trips; Convoy; Profile. The Expenses module remains available from trip context and the dashboard. Other module entry points are listed in the screen inventory and must not be removed.

## Guards and transitions
Splash → onboarding → Home; account sign-in/registration is available from Profile and does not block local destinations. Profile → registration/sign-in/Google/password reset or signed-in profile/settings → logout/account deletion. Deep links/QR invitations remain untrusted: authenticate, preview and confirm before joining. Trip detail → itinerary → convoy roster → active map → milestones/pit stops → completion. Vehicle detail → documents, maintenance, fuel and history. Emergency assistance is reachable from home and trip with best-effort disclaimer.

The Profile destination includes account details, verification status, local contacts, notification preferences, privacy defaults, appearance, sign-out and reauthenticated deletion. Network-dependent auth and private photo actions display recoverable errors; local profile/settings forms work offline. A stored location-sharing default never starts collection or substitutes for future per-trip consent.

Deep links/QR invitations are untrusted: authenticate, preview and confirm before joining. A code is never authorization. Back preserves local drafts. Account switch isolates private caches. Active-driving state minimizes choices and avoids complex editing.

## Approved Phase 05 M1 vehicle flow

The Vehicles tab opens an owner-scoped Garage. Authenticated flow: Garage → Add vehicle → Vehicle details; Garage → Vehicle details → Edit vehicle; Vehicle details → confirmed delete → Garage. Home's “Your garage” opens Garage and displays only the real local vehicle count/empty/signed-out state. Nested routes carry only an opaque vehicle ID; repository lookup always pairs it with active Auth UID. Signed-out access displays an authentication-required state and never reuses prior-account UI state. Type selection controls applicable form fields. No M2–M4 action or route is exposed in M1. See [Phase 05 M0 design](../technical/PHASE_05_VEHICLE_MANAGEMENT.md).

M2 adds Vehicle details → Vehicle documents, Fuel log and mileage, or Odometer history. Document import selects a category before opening the system picker. Viewing uses the in-app preview. Fuel and odometer forms return to their respective lists after saving. Deletion requires confirmation.


## Phase 05 M3 navigation

Vehicle details opens Service history, Maintenance reminders or Maintenance expenses using the existing owner-checked vehicle route. Service details and forms, expense forms and reminder modification remain within their respective sections. A local notification opens the vehicle reminder section after validating the opaque route ID. The repository checks current ownership.
