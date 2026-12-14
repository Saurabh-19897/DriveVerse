# Phase 04 Authentication and User Profile Design

**Status:** Approved local implementation design for Phase 04. No remote resource is deployed or changed.

## Scope and requirement mapping

Phase 04 covers only `USR-001` through `USR-012` in `docs/business/FEATURES.md`:

| ID | Requirement | Implementation boundary |
|---|---|---|
| USR-001 | Splash screen and onboarding | Reuse the Phase 02 splash, onboarding and local completion preference. The app remains usable without an account. |
| USR-002 | User registration and login | Firebase Authentication session; email/password and Google provider entry points. |
| USR-003 | Email/password authentication | Firebase email registration, sign-in, email verification and sign-out. Never persist passwords. |
| USR-004 | Google Sign-In | Android Credential Manager returns a Google ID token; Firebase exchanges it for the app session. |
| USR-005 | Password reset | Firebase reset email request with a non-enumerating success message. |
| USR-006 | User profile management | Local Room profile scoped to the Firebase UID. Firebase remains the authority for email and verification state. |
| USR-007 | Profile photo | Existing private `profile-photos` Edge Function path; persist only the opaque owner-scoped object path locally. |
| USR-008 | Emergency contacts | Local, UID-owned Room rows. Never synced or included in logs. |
| USR-009 | Notification preferences | Per-user local preference rows plus the existing Android notification permission. Token registration remains opt-in and best-effort. |
| USR-010 | Privacy settings | Local defaults are private/off. A saved location-sharing default is not consent for a trip or permission to collect location. |
| USR-011 | Account deletion | Reauthenticate as required, remove the known private photo, unregister this device token, delete the Firebase identity, then atomically clear that UID's Room data. Persist a minimal retry record for recoverable partial completion. |
| USR-012 | Logout | Attempt own-token removal and invalidate the device FCM token before Firebase sign-out; always clear Google Credential Manager state. |

The feature table and test cases currently contain generic acceptance templates. This document refines the technical boundaries without changing the approved feature IDs or adding Phase 05 business behavior.

## Identity and storage ownership

- Firebase Authentication is the sole identity and session authority. The Firebase UID is the immutable owner key for all local account rows. The UI and API do not accept a UID as an editable profile field.
- `AuthStateListener` restores sessions through the Firebase SDK. A missing Firebase configuration produces a signed-out state; it does not create a demo identity or bypass authentication.
- Email, display name supplied by a provider, and email verification are read from Firebase. The user may edit the local DriveVerse display name, which does not silently change provider-account data.
- The approved `docs/technical/DATABASE_SCHEMA.md` model assigns profile and preferences to Room. This governs over the optional Supabase preference in the Phase 04 request. Room is the authority for profile edits, emergency contacts and settings; data is per-device and is not cross-device synchronized.
- Room migration `1 -> 2` will add constrained UID-owned profile, notification preference, privacy preference, emergency contact and account-deletion retry tables with timestamps and ownership foreign keys. Destructive migration fallback is prohibited.
- Profile photos use the existing authenticated `private-storage` Edge Function. Its existing 2 MiB type/size validation, owner-hash path and short-lived download grants apply. Android stores no service-role key, permanent signed URL or caller-selected owner path. If the local Edge service or network is unavailable, photo changes fail visibly and the current saved profile remains intact.
- Emergency contacts and profile/settings data stay in the Android app sandbox. They are not added to Realtime Database, Supabase tables or backup exports. Account switching queries only rows whose owner UID is the current Firebase identity.

## Authentication flows and validation

1. Splash and onboarding remain local and do not require authentication. The Home and other Phase 02 destinations remain reachable when signed out.
2. Registration trims and validates email, validates a bounded display name and a minimum password length, creates a Firebase email/password identity, sends verification, and provisions the optional low-privilege Supabase claim using the existing authenticated function. Claim provisioning failure does not undo Firebase registration or expose elevated access.
3. Sign-in uses Firebase email/password or Credential Manager Google ID token exchange. UI errors are mapped to stable generic messages; exceptions, tokens, credentials and email contents are not logged.
4. Password reset validates the address locally, calls Firebase, and shows the same confirmation for existing and unknown accounts.
5. A verification reminder is shown for unverified email identities. Local-only features remain accessible. Google provider verification is taken from Firebase state.
6. Forms have loading, validation, recoverable error and success states. Authentication and photo operations require network access; local profile, contact and preference edits work offline.

Validation limits: display name 1–60 trimmed characters; email is trimmed and Firebase-validated; password is at least 8 characters and is held only in the form state until the Firebase call completes; emergency contact name 1–60 characters, phone 7–15 digits with an optional leading `+`, and relationship up to 40 characters. Limit each account to five contacts. All fields are length-bounded before persistence.

## API and authorization boundary

- No Phase 04 profile CRUD Edge Function is added because profile records are approved as local Room data. No Supabase profile table or PostgreSQL migration is needed.
- Reuse `provision-firebase-role` only for optional server-side assignment of the existing low-privilege claim. Never send a caller-supplied UID or role.
- Reuse `private-storage` for profile-photo upload, signed download and deletion. The Edge Function derives identity from the verified Firebase ID token and enforces the owner-hash path.
- No service-role credential is packaged in Android. The Android client only uses the existing Supabase publishable key and Firebase ID token contract.
- Realtime Database business paths remain closed. The only use in this phase is the existing self-owned device-token path, which is removed during logout/deletion where available.

## Notification and privacy behavior

- Notification categories default off per account. Android OS notification permission is separately checked; both user preference and OS permission must allow registration/display. FCM is best-effort and not an emergency channel.
- Logging out removes the current account's known token registration before sign-out and attempts to delete the device's FCM token. If RTDB is offline, token invalidation is still attempted locally; stale registration cleanup is retried when a later authenticated token refresh occurs. No token value is logged.
- `locationSharingDefault` is false and only a convenience preference for a later explicit per-trip prompt. It never starts location collection, grants Android location permission, or changes Phase 03 rules.
- Privacy preferences are device-local and default to private/off. No analytics consent or profile visibility is inferred from notification or location settings.

## Account deletion and partial failure

Deletion requires explicit confirmation and Firebase's recent-authentication requirement. Firebase errors are shown as recoverable; the app does not silently sign out or claim deletion succeeded.

1. Save a minimal Room retry row with the current UID and known photo object path before remote cleanup.
2. Delete only that photo through the existing owner-checked function; treat an already-missing object as idempotent success.
3. Remove the current device token while the Firebase identity still exists.
4. Delete the Firebase identity. If any earlier step or the Firebase request fails, retain the retry row and identity so the user can retry after the relevant network or reauthentication issue is fixed.
5. On confirmed identity deletion, use one Room transaction to delete that UID's profile, preference, contact and retry rows. Startup recovery can finish local deletion for a retry row marked as identity-deleted.

No client can enumerate arbitrary remote objects or erase data outside the known account-owned photo and device-token records in this phase. The local model has no other remote personal records. Any future cloud profile store requires a separate approved design with owner-scoped authorization, RLS tests and a tested deletion API before use.

## Error and state contract

The UI distinguishes signed-out, loading, signed-in/unverified, offline/local-only, provider unavailable, invalid form, rate-limited, reauthentication required, and deletion cleanup pending. Error messages are fixed safe text, not SDK exception strings. Local profile/contact/settings writes are transactional and preserve unrelated UIDs' data. A failed photo upload leaves the old photo reference intact.

Free-tier limits: Firebase Authentication/RTDB and Supabase Edge Function/Storage usage remain subject to current Spark/Free quotas and availability. Authentication can be unavailable offline; local records remain usable on the device. Supabase can pause on its free tier. No delivery, cross-device sync, service availability or scale guarantee is made.

## Verification plan

- Kotlin unit tests: input boundaries and Firebase error mapping; profile ownership and deletion state transitions where they can be tested without Android runtime.
- Room migration test: version 1 to 2 retains foundation metadata, adds constrained tables, and proves UID isolation and cascade cleanup.
- Firebase Auth and RTDB emulator tests: registration/login/password reset/account deletion behavior through the local Auth emulator; self-owned device token cleanup and continued denial of business paths.
- Edge Function tests: reuse existing token verification and owner-path tests for profile-photo operations; no client-supplied identity or service-role secret.
- Android Compose/instrumentation tests: onboarding remains accessible signed out, form states, profile preferences and deletion confirmation where an emulator/device is available.
- Debug and release builds, unit tests, lint, Deno tests/type checks, Firebase emulator tests, and local PostgreSQL security tests are recorded with actual command results. No remote deployment is part of this phase.
