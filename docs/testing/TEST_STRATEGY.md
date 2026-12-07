# Test Strategy

No suite was run in Phase 01.
- Unit: domain use cases, validators, expense arithmetic, permission/freshness policies.
- Integration: Room migrations, repositories, offline retries/idempotency, account isolation.
- UI: Compose states, TalkBack, large text, permission denial, offline/stale/error.
- Firebase rules: Emulator Suite default-deny, member/leader and outsider/cross-trip/self-promotion cases before access.
- Supabase only if approved: token signature/issuer/audience/expiry, RLS and private-file isolation.
- Security/privacy: replay/guessing, secret scans, consent, retention/deletion.
- Device/performance: battery, background limits, GPS/network failures, voice NAT.
- Quota: Spark/provider boundaries and no-paid fallback.

Record command, environment, date, evidence and defect IDs before marking a case passed.
