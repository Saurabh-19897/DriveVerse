# Navigation Structure

## Top-level
Home (next trip, connection and sharing state); Trips (plans, active convoy, history); Vehicles; Expenses; Profile (preferences, emergency contacts, privacy/account).

## Guards and transitions
Splash → onboarding → sign-in/create account → home. Local-only content may remain without sign-in where privacy allows. Trip detail → itinerary → convoy roster → active map → milestones/pit stops → completion. Vehicle detail → documents, maintenance, fuel and history. Emergency assistance is reachable from home and trip with best-effort disclaimer.

Deep links/QR invitations are untrusted: authenticate, preview and confirm before joining. A code is never authorization. Back preserves local drafts. Account switch isolates private caches. Active-driving state minimizes choices and avoids complex editing.
