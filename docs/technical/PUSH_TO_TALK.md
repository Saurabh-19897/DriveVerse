# Push-to-Talk Design

Optional and unimplemented. WebRTC offer/answer/ICE signaling would be short-lived, bounded and member-authorized. Microphone permission is contextual. Show press/release state, speaker, session and teardown. Single-speaker arbitration needs trusted authority; client races are unsafe.

STUN discovers connectivity but does not relay media; NAT/firewalls can block peers. The approved future design permits self-hosted Coturn only when it can run at zero investment; no uptime or capacity guarantee is implied, and no TURN service is configured in Phase 02. On failure show disconnected and use the recorded-message fallback. Keep recordings local by default with explicit size, privacy, and retention controls. Never show queued audio as delivered.
