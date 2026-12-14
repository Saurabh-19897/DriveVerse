-- Reapply least-privilege table ACLs after platform default grants.
revoke all on table public.api_rate_limit_events from public, anon, authenticated, service_role;
