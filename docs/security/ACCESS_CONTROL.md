# Access Control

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

## RTDB rules
Current Phase 03 rules deny the root and every business path. The sole exception is `/deviceTokens/{uid}/{deviceKey}` for authenticated users whose UID matches the path. Token structure, platform and timestamps are validated. No trip membership, location, invitation, message or leader action is available. Add business paths only with emulator-proven member/leader checks; never trust client role values.

## Supabase Phase 03
Supabase direct client storage access is denied for the five DriveVerse private buckets by a restrictive policy. Edge Functions verify Firebase JWT signature, issuer, audience, expiration, UID and owner-hash path; authenticated requests also check Firebase account existence and disabled state. When Identity Platform returns `validSince`, the request compares Firebase ID-token `auth_time` (seconds) to that revocation boundary (seconds) and rejects strictly older sessions. An omitted `disabled` field follows Firebase Admin's enabled default, and omitted `validSince` means no revocation boundary is recorded; malformed present values fail closed. The Identity Toolkit OAuth access token used for this lookup is cached in memory for four minutes, but account state is checked on every request. The rate-limit event table and RPC are server-only. The development notification sender reads the caller's token records with their Firebase ID token under the UID rule; the service account has no RTDB scope. No trip membership/file sharing policy is implemented.
