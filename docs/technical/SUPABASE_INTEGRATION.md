# Supabase Integration Plan — Unapproved

Supabase Free, Edge Functions and private Storage appear in the target stack but conflict with the instruction against a separately hosted backend. No project, CLI config, migration, function or bucket is authorized/created. Defer until boundary is resolved.

If later approved: private buckets, RLS ownership/membership, trusted TypeScript functions verifying Firebase JWT signature/issuer/audience/expiry, server-only service-role secrets. Current checked Free terms show 2 projects, 500 MB DB/project, 1 GB Storage, 5 GB cached + 5 GB uncached egress, 500k function invocations and inactivity pause after one week. Recheck; do not assume backup/SLA.
