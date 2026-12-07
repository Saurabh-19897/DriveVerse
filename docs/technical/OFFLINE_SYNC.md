# Offline Synchronization

Room is authority for local-only state. Queued operations need stable ID, account scope, entity version, creation time and idempotency key. Retry transient failures with capped exponential backoff/jitter; pause for offline/auth/quota denial. Isolate account queues. Conflicts are entity-specific: preserve drafts, expose record conflicts, append idempotent ledger events, never merge location as live. Show pending/synced/conflict/failed. Do not destructively overwrite after sync failure. WorkManager is optional future tooling, not a guaranteed schedule.
