# Push-to-Talk Design

Optional and unimplemented. WebRTC offer/answer/ICE signaling would be short-lived, bounded and member-authorized. Microphone permission is contextual. Show press/release state, speaker, session and teardown. Single-speaker arbitration needs trusted authority; client races are unsafe.

STUN discovers connectivity but does not relay media; NAT/firewalls can block peers. No free TURN guarantee. Coturn entails hosting cost and is outside current boundary. On failure show disconnected and use text. Recorded messages need separate storage/privacy/size/retention approval; default local-only. Never show queued audio as delivered.
