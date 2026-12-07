# Security and Threat Model

Protect accounts, membership, location, vehicles, documents, contacts and communications from malicious clients, outsiders, replay, guessed invitations, lost devices, compromised dependencies and outages. Policy only; no controls are implemented.

## Required controls
- Firebase Auth identifies a user; client config is public, not authorization.
- RTDB rules default-deny and verify authenticated trip membership on every path. Members write approved own-UID fields; only current leader performs enumerated leader changes. Validate keys, types, sizes and transitions; prevent self-enrollment/role changes.
- Author and test rules in Firebase Emulator Suite, including adversarial denials, before listeners/writes. If rules cannot support invites, transfer or abuse control safely, defer rather than loosen.
- If Supabase is approved, private buckets/RLS; trusted functions verify Firebase token signature, issuer, audience and expiry.
- Protect invite tokens from guessing/replay with entropy, expiry and one-time use. Client checks are not trusted rate limits.
- Never commit service accounts, signing keys/passwords, API secrets, user data or location. No privileged credentials in Android.
- Location/microphone are explicit, visible, revocable; stop location on leave/completion/sign-out/revocation. Exclude location, contacts, tokens and file content from logs.
- Bound listeners, payloads and retries. FCM/SOS are best effort. Review dependency permissions.

Legal/privacy review, secure deletion, rule tests and incident planning are gates before real data.
