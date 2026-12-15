# Offline Synchronization

Room is authority for local-only state. Queued operations need stable ID, account scope, entity version, creation time and idempotency key. Retry transient failures with capped exponential backoff/jitter; pause for offline/auth/quota denial. Isolate account queues. Conflicts are entity-specific: preserve drafts, expose record conflicts, append idempotent ledger events, never merge location as live. Show pending/synced/conflict/failed. Do not destructively overwrite after sync failure. WorkManager is optional future tooling, not a guaranteed schedule.

### Phase 05 vehicle behavior: local-only, no sync queue

Approved vehicle data is Room-authoritative and has no remote counterpart. M1 vehicle CRUD works offline with a valid Auth session and has no pending/synced state, retry queue, conflict resolution or network-restoration action. Sign-out retains rows but prevents access until the same UID returns; account switching clears UI state. This is intentionally not cross-device synchronization. Existing Phase 04 account deletion remains the lifecycle coordinator, and profile FK cascade removes only the target UID's vehicle rows.
