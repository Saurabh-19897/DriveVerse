# Security and privacy

**Status:** Security baseline for the planned zero-investment architecture. No Firebase resources or app features are configured.

## Project-wide rules

- Never enable Firebase Blaze or Google Cloud billing; do not attach a payment method.
- Never commit service-account credentials, signing keys/keystores, signing passwords, private API credentials, `.env` secrets, runtime user data, or personal location data.
- Do not put server credentials in the Android app. Android Firebase configuration is extractable by design; authorization comes from Firebase Authentication and strict rules.
- No SMS authentication, Cloud Functions, Cloud Storage, Google Maps APIs, paid APIs, or paid hosting. Supabase Free is approved as a future target and must use strict RLS; it is not configured in Phase 02.
- Keep dependencies minimal and reviewed; reject dependencies with payment requirements.

## Authentication and session handling

- Support email/password and Google sign-in through Firebase Authentication; never request SMS verification.
- Require an authenticated UID for private trip data. Handle sign-out and account changes without leaking cached data between accounts.
- Do not store passwords or OAuth tokens in preferences, logs, or JSON exports. Use platform/Firebase-supported session handling.
- Treat Firebase client configuration as public identifiers, never as proof of authorization.

## Realtime Database authorization

Before enabling listeners or writes, author and test rules with default-deny behavior. Rules must enforce:

- Authenticated UID matches the trip membership record for trip reads and member-scoped writes.
- Users cannot create their own membership, change their role, or alter `leaderUid` to gain authority.
- Only the existing leader can perform explicitly defined leader operations, with validation of allowed fields and target users.
- Members can update only their own approved profile/location fields; one member cannot overwrite another's data.
- Every write validates type, required fields, value size, and allowed path. Avoid broad parent grants that override narrower rules.
- Unauthenticated access is denied. UI checks never replace database rules.

Without trusted Cloud Functions, invitation, membership, role-transfer, and race-condition flows need careful rules-only design and adversarial emulator tests. Use high-entropy, short-lived invite tokens; avoid exposing membership trees for user discovery. If a secure flow cannot be expressed with rules, defer it instead of adding a server or weakening authorization.

## Location consent and lifecycle

- Location sharing is off by default and requires clear affirmative per-trip consent. Explain who sees it, what is shared, and when it ends.
- Request the least Android permission needed. Background access, if necessary, must be separately justified; denial must not block core local features.
- Show active sharing and last update. Stop writes when the user leaves/completes a trip, signs out, revokes consent, or removes permission. Clean up listeners and shared location data.
- Use adaptive GPS intervals to reduce battery, data use, and exposure. Never log precise coordinates or include them in crash breadcrumbs.
- Do not describe convoy location as emergency-grade or guaranteed continuous tracking.

## Local data and offline behavior

- Store vehicle records, personal expenses, photos, documents, and private trip notes locally by default. Use app-private storage and scoped storage APIs.
- Use Room for structured data, DataStore for small preferences, and JSON for deliberate user-controlled import/export. Warn that exported files may contain sensitive data; do not auto-sync them.
- Clear or isolate cached private data at sign-out/account switch. Define cloud deletion and retention before sharing data.
- Do not hardcode encryption keys. Document that app-private storage does not protect data on a compromised device.
- Queue only safe idempotent changes. Discard stale presence/location updates rather than replaying them after extended offline time.

## Quotas and operational safety

- Design for Firebase Spark Realtime Database ceilings. Coalesce location writes, bound histories, scope listeners, and monitor usage. Quota exhaustion must show shared-data unavailable, not trigger a paid upgrade.
- Firebase rules do not provide general-purpose server-side rate limiting. Restrict write frequency and payload size in rules where possible; defer abuse-sensitive flows needing trusted enforcement.
- FCM delivery is best effort; local notifications depend on OS permission/scheduling. Neither is an emergency channel.
- WebRTC without TURN may fail behind NAT/firewalls. Do not promise reliability or show a false connected state.
- OpenFreeMap is free but as-is with no SLA. Preserve attribution; do not describe it as guaranteed navigation.

## Logs and review

- Use Crashlytics only for diagnostics; exclude personal identifiers, precise location, document content, and tokens from logs and custom keys.
- Provide a way to stop sharing and delete shared trip data before inviting testers.
- Re-check official Firebase, Android, OpenFreeMap, and GitHub free-tier/security documentation before implementation and releases because quotas and terms can change.

> Canonical expanded documentation: [security/SECURITY.md](security/SECURITY.md). This legacy document is retained to preserve existing content.
