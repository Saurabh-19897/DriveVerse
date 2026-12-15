# Structured Wireframe Descriptions

Descriptions are design requirements, not implemented screens.

## Home
App bar/profile, next-trip card, convoy status/freshness, vehicle/reminder tiles, Plan Trip action, location-sharing state and bottom navigation. Offline state distinguishes local from remote.

## Vehicle dashboard
**M1:** Garage list/empty state and Add vehicle action. Vehicle details show saved profile fields plus the latest odometer derived from the canonical initial reading when present; Edit and confirmed Delete actions. Car/motorcycle form shows applicable optional specifications and registration/insurance inputs, with field validation and recoverable errors. **Later only when separately authorized:** document, fuel, service, reminder, expense and statistics areas. M1 has no preview vehicle rows or later-feature actions.

## Trip planner
Endpoints, ordered waypoints, map preview, departure, itinerary, labeled fuel/budget estimates, checklist and save. Manual route works without provider.

## Live convoy map
Attributed map, member list, timestamps, separation state and sharing control. Stale/offline distinct; list fallback.

## Push-to-talk
Press-and-hold, speaker/session, mic permission and stop. Truthful disconnected state; text fallback.

## Milestones
Leader-configured list, individual/group progress, completion time, optional celebration and manual fallback.

## Pit stops
Category filters, sourced route results, manual selection, leader approval and arrival/departure. Quota state permits manual entry.

## Emergency
SOS confirm/cancel, call contact, consent-based location, breakdown/lost convoy and acknowledgement. Prominent best-effort disclaimer; simulated mode unmistakable.
