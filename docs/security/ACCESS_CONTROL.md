# Access Control

Phase 05 M4 uses the authenticated UID for each snapshot and rechecks the session before publishing it. Record navigation revalidates ownership in the destination repository.

Enforce at the database/service boundary; UI visibility is not authorization.

| Resource/action | Regular user | Vehicle owner | Trip member | Trip leader | Unauthenticated |
|---|---|---|---|---|---|
| Own profile/preferences | Own fields | Same | Same | Same | Deny |
| Private vehicle/docs | Deny | Own only | No automatic access | No automatic access | Deny |
| Local journal/expenses | Own | Own | Explicit sharing only | Same | Private local |
| Trip metadata | No access unless member | Same | Read allowed fields | Read | Deny |
| Own membership/location | None unless member | Same | Own approved fields | Same | Deny |
| Other member private data | Deny | Deny | Minimum shared state | Minimum needed | Deny |
| Invite/member/leader changes | Deny | Deny | Deny except approved join | Enumerated validated actions | Deny |
| Supabase files | Deny | Own only | Explicit trip policy only | No automatic access | Deny |

### Approved Phase 05 local vehicle boundary

M1 vehicle/profile and odometer rows are device-local Room data, not RTDB or Supabase resources. `AuthRepository.currentUser().uid` is the only owner authority; repository APIs do not accept UID from UI, route or request payload. Every DAO read/update/delete filters `(owner_uid, vehicle_id)`; guessed or edited route IDs therefore resolve only within the active owner's scope. Sign-out and account switches clear presented data while retaining local rows; matching UID reauthentication restores access. `user_profiles` ownership and vehicle→odometer foreign keys cascade deletion only within the owner's account. Existing Firebase business-path default denial is unchanged. No Firebase or Supabase configuration change is required.

Future document files (VEH-005, not M1) are app-private and owner/vehicle-associated, opened only after metadata and active UID checks. No public URLs, cloud file access or cross-account URI reuse. App-private storage without app-layer encryption does not protect against rooted/compromised or unlocked-device access; no claim of guaranteed flash erasure.

## RTDB rules
Current Phase 03 rules deny the root and every business path. The sole exception is `/deviceTokens/{uid}/{deviceKey}` for authenticated users whose UID matches the path. Token structure, platform and timestamps are validated. No trip membership, location, invitation, message or leader action is available. Add business paths only with emulator-proven member/leader checks; never trust client role values.

## Supabase Phase 03
Supabase direct client storage access is denied for the five DriveVerse private buckets by a restrictive policy. Edge Functions verify Firebase JWT signature, issuer, audience, expiration, UID and owner-hash path; authenticated requests also check Firebase account existence and disabled state. When Identity Platform returns `validSince`, the request compares Firebase ID-token `auth_time` (seconds) to that revocation boundary (seconds) and rejects strictly older sessions. An omitted `disabled` field follows Firebase Admin's enabled default, and omitted `validSince` means no revocation boundary is recorded; malformed present values fail closed. The Identity Toolkit OAuth access token used for this lookup is cached in memory for four minutes, but account state is checked on every request. The rate-limit event table and RPC are server-only. The development notification sender reads the caller's token records with their Firebase ID token under the UID rule; the service account has no RTDB scope. No trip membership/file sharing policy is implemented.

## Phase 05 M3 access

Room foreign keys bind services, expenses and reminders to the same owner and vehicle. Repository operations look up records using the current authenticated UID. A notification route carries an opaque vehicle ID and is checked again when opened. Sign-out and account switching remove visible vehicle notices. Vehicle and confirmed account deletion remove only the affected records.
