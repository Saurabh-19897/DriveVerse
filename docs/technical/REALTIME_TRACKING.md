# Realtime Tracking Design

Location is off by default. Per-trip affirmative consent describes audience, precision, cadence and stop conditions. Request foreground permission first; background access/foreground service needs separate Android policy, UX and battery review. Denial leaves manual/local use.

Keep current point with accuracy/time by default. Filter invalid jumps; show freshness conservatively. Adaptive cadence reduces battery/data. RTDB rules enforce membership and own-UID writes. Reconnect with backoff but never replay stale location as current. Stop updates/listeners on revocation, permission loss, leave/completion/sign-out; attempt deletion. OS/OEM may suspend background work; no continuity guarantee.
