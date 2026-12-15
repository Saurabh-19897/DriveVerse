# Security and Threat Model

Phase 05 M4 reads only the active UID's vehicle and child records in a Room transaction. Foreign routes return unavailable. No cloud vehicle path or security-rule change is introduced.

Protect accounts, membership, location, vehicles, documents, contacts and communications from malicious clients, outsiders, replay, guessed invitations, lost devices, compromised dependencies and outages. Phase 04 implements local account/profile controls for USR-001–USR-012; it does not open trip/business database paths or claim live cloud deployment or end-to-end live security verification.

Phase 05 M1 and M2 are authorized for VEH-001–VEH-008. Derive owner UID from Firebase Auth at the repository boundary, scope DAO operations by UID and vehicle ID, and clear prior-account UI state on sign-out or switch. M2 documents use opaque filenames in app-private owner-scoped directories. The in-app viewer checks ownership before rendering. Pending deletion and orphan reconciliation recover interrupted file operations. No vehicle RTDB path, Firebase Storage, Supabase upload, backup/export, or synchronization is permitted. VEH-009–VEH-014 remain unauthorized.

## Required controls
- Firebase Auth identifies a user; client config is public, not authorization. Local Android configuration defaults debug to the Firebase demo emulators and release to disabled until explicit opt-in.
- Room profile, notification, privacy and emergency-contact queries derive ownership from the current Firebase UID. Emergency contacts and profile data remain local; account deletion requires reauthentication and a persisted retry phase.
- Current RTDB rules default-deny and permit only own device-token records. All trip/business paths remain locked. The emulator test suite covers own/cross-user, unauthenticated, malformed and locked-path cases.
- Trusted Supabase functions verify Firebase token signature, issuer, audience, expiry and UID. Private storage verifies owner-hash path, checks bounded MIME/signatures, and serves only short-lived signed links. A restrictive policy blocks direct client access.
- `verify_jwt=false` is limited to functions that replace gateway validation with manual Firebase JWT verification before privileged work.
- The development notification sender uses the verified caller's Firebase ID token and RTDB's UID rule to read only that caller's device tokens. The service account does not receive RTDB access; it is used for Firebase account-state lookup, custom-claim provisioning and FCM send. The database URL must use a Firebase RTDB host before the ID token is forwarded.
- Protect invite tokens from guessing/replay with entropy, expiry and one-time use. Client checks are not trusted rate limits.
- Never commit service accounts, signing keys/passwords, API secrets, user data or location. No privileged credentials in Android. `.env.example` files contain placeholders only; real secrets are ignored and server-only.
- Location/microphone are explicit, visible, revocable; stop location on leave/completion/sign-out/revocation. Exclude location, contacts, tokens and file content from logs.
- Bound listeners, payloads and retries. FCM/SOS are best effort. Review dependency permissions.

Live configuration, legal/privacy review, secure deletion, successful emulator/SQL tests and incident planning remain gates before real data or deployment. The shared Edge Function verifier now checks Firebase account existence, disabled status and session revocation online through Identity Platform; it fails closed on lookup errors. Deno tests cover active, disabled, deleted and revoked accounts. A live OAuth exchange and exact IAM permissions remain unverified, and the per-request account lookup adds a Firebase Auth API request.

## Phase 05 M3 security

Service, expense and reminder access derives the current Firebase UID and checks the vehicle relationship. Notification work rechecks the active owner, revision, preference, Android permission and channel before posting. Notification text excludes registration, policy and PUC identifiers. No vehicle cloud path is added. Local data remains subject to the device protection limits described above.
