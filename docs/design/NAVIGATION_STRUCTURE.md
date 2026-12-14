# Navigation Structure

**Status:** Phase 02 five-tab navigation is retained. Phase 04 adds real Firebase account flows inside the Profile destination. The primary bottom destinations remain Home, Vehicles, Trips, Convoy, and Profile. Other functional modules remain reachable through nested destinations, dashboard shortcuts, or contextual navigation. Local screens remain usable signed out; no fake authentication is used.

## Top-level
Home; Vehicles; Trips; Convoy; Profile. The Expenses module remains available from trip context and the dashboard. Other module entry points are listed in the screen inventory and must not be removed.

## Guards and transitions
Splash → onboarding → Home; account sign-in/registration is available from Profile and does not block local destinations. Profile → registration/sign-in/Google/password reset or signed-in profile/settings → logout/account deletion. Deep links/QR invitations remain untrusted: authenticate, preview and confirm before joining. Trip detail → itinerary → convoy roster → active map → milestones/pit stops → completion. Vehicle detail → documents, maintenance, fuel and history. Emergency assistance is reachable from home and trip with best-effort disclaimer.

The Profile destination includes account details, verification status, local contacts, notification preferences, privacy defaults, appearance, sign-out and reauthenticated deletion. Network-dependent auth and private photo actions display recoverable errors; local profile/settings forms work offline. A stored location-sharing default never starts collection or substitutes for future per-trip consent.

Deep links/QR invitations are untrusted: authenticate, preview and confirm before joining. A code is never authorization. Back preserves local drafts. Account switch isolates private caches. Active-driving state minimizes choices and avoids complex editing.
