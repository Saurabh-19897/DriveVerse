# Security and Threat Model

Protect accounts, membership, location, vehicles, documents, contacts and communications from malicious clients, outsiders, replay, guessed invitations, lost devices, compromised dependencies and outages. Phase 03 implements only the integration foundation described below; no business-data controls, live cloud deployment or end-to-end live security verification is claimed.

## Required controls
- Firebase Auth identifies a user; client config is public, not authorization. Local Android configuration defaults debug to the Firebase demo emulators and release to disabled until explicit opt-in.
- Current RTDB rules default-deny and permit only own device-token records. All trip/business paths remain locked. The emulator test suite covers own/cross-user, unauthenticated, malformed and locked-path cases.
- Trusted Supabase functions verify Firebase token signature, issuer, audience, expiry and UID. Private storage verifies owner-hash path, checks bounded MIME/signatures, and serves only short-lived signed links. A restrictive policy blocks direct client access.
- `verify_jwt=false` is limited to functions that replace gateway validation with manual Firebase JWT verification before privileged work.
- The development notification sender uses the verified caller's Firebase ID token and RTDB's UID rule to read only that caller's device tokens. The service account does not receive RTDB access; it is reserved for Auth custom-claim provisioning and FCM send. The database URL must use a Firebase RTDB host before the ID token is forwarded.
- Protect invite tokens from guessing/replay with entropy, expiry and one-time use. Client checks are not trusted rate limits.
- Never commit service accounts, signing keys/passwords, API secrets, user data or location. No privileged credentials in Android. `.env.example` files contain placeholders only; real secrets are ignored and server-only.
- Location/microphone are explicit, visible, revocable; stop location on leave/completion/sign-out/revocation. Exclude location, contacts, tokens and file content from logs.
- Bound listeners, payloads and retries. FCM/SOS are best effort. Review dependency permissions.

Live configuration, legal/privacy review, secure deletion, successful emulator/SQL tests and incident planning remain gates before real data or deployment. Current Firebase JWT checks do not perform online token-revocation lookup; expired/revoked-but-unexpired tokens may be accepted until expiry.
