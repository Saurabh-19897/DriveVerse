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
Default deny at root. Verify UID and membership for exact trip. Validate path, own UID, changed keys, field bounds and transitions. Avoid broad parent grants. Never trust client role/leader values. Defer invite/rate controls if rules-only security is unproven.

## Supabase (future phase)
Supabase Free is an approved future target, not configured in Phase 02. Use private Storage, row-level security for ownership/membership, verified Firebase JWTs where applicable, and server-only secrets. Keep one authority for each entity and validate policies before client access.
