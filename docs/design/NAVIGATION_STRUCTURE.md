# Navigation Structure

**Status:** Approved destinations; Phase 02 navigation implementation is in progress. The primary bottom destinations are Home, Vehicles, Trips, Convoy, and Profile. Other functional modules remain reachable through nested destinations, dashboard shortcuts, or contextual navigation. Authentication guards and external deep links remain future integration points; no fake authentication is used.

## Top-level
Home; Vehicles; Trips; Convoy; Profile. The Expenses module remains available from trip context and the dashboard. Other module entry points are listed in the screen inventory and must not be removed.

## Guards and transitions
Splash → onboarding → sign-in/create account → home. Local-only content may remain without sign-in where privacy allows. Trip detail → itinerary → convoy roster → active map → milestones/pit stops → completion. Vehicle detail → documents, maintenance, fuel and history. Emergency assistance is reachable from home and trip with best-effort disclaimer.

Deep links/QR invitations are untrusted: authenticate, preview and confirm before joining. A code is never authorization. Back preserves local drafts. Account switch isolates private caches. Active-driving state minimizes choices and avoids complex editing.
