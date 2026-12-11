begin;
select plan(13);

select ok(
  (select relrowsecurity from pg_class where oid = 'public.api_rate_limit_events'::regclass),
  'rate limit table has row-level security enabled'
);
select ok(
  not has_table_privilege('anon', 'public.api_rate_limit_events', 'select')
    and not has_table_privilege('authenticated', 'public.api_rate_limit_events', 'select'),
  'anonymous and signed-in clients cannot read rate limit rows'
);
select ok(
  not has_function_privilege('anon', 'public.consume_rate_limit(text,text,integer,integer)', 'execute')
    and not has_function_privilege('authenticated', 'public.consume_rate_limit(text,text,integer,integer)', 'execute'),
  'anonymous and signed-in clients cannot call the privileged rate-limit function'
);
select ok(
  has_function_privilege('service_role', 'public.consume_rate_limit(text,text,integer,integer)', 'execute'),
  'only the trusted Edge Function service role can consume a rate limit'
);
select ok(
  (select relrowsecurity from pg_class where oid = 'storage.objects'::regclass),
  'Storage object access is subject to row-level security'
);
select ok(
  exists (select 1 from pg_policies where schemaname = 'storage' and tablename = 'objects'
          and policyname = 'driveverse_private_buckets_require_edge_functions' and permissive = 'RESTRICTIVE'),
  'DriveVerse private buckets have a restrictive no-direct-client policy'
);
select is(
  (select count(*)::integer from storage.buckets
   where id in ('profile-photos', 'vehicle-documents', 'vehicle-images', 'trip-memories', 'voice-messages') and public = false),
  5,
  'all five DriveVerse buckets are private'
);

select ok(
  not public.consume_rate_limit('pgtap-invalid-cap', 'directions', 0, 60)
    and not public.consume_rate_limit('pgtap-invalid-window', 'directions', 1, 0)
    and not public.consume_rate_limit('pgtap-invalid-scope', 'unknown', 1, 60)
    and not public.consume_rate_limit(null, 'directions', 1, 60),
  'rate limiter rejects null or out-of-range inputs'
);
select ok(
  public.consume_rate_limit('pgtap-rate-subject', 'directions-minute', 1, 60),
  'rate limiter allows the first request in a window'
);
select ok(
  not public.consume_rate_limit('pgtap-rate-subject', 'directions-minute', 1, 60),
  'rate limiter denies requests beyond the configured cap'
);
select ok(
  exists (
    select 1 from public.api_rate_limit_events
    where scope = 'directions-minute'
      and subject_hash = encode(extensions.digest(convert_to('pgtap-rate-subject', 'UTF8'), 'sha256'), 'hex')
  ) and not exists (
    select 1 from public.api_rate_limit_events where subject_hash = 'pgtap-rate-subject'
  ),
  'rate limiter persists only a subject hash'
);
insert into public.api_rate_limit_events (subject_hash, scope, requested_at)
values (
  encode(extensions.digest(convert_to('pgtap-expired-window', 'UTF8'), 'sha256'), 'hex'),
  'directions-minute',
  clock_timestamp() - interval '61 seconds'
);
select ok(
  public.consume_rate_limit('pgtap-expired-window', 'directions-minute', 1, 60),
  'rate limiter allows a request after the previous event exits the rolling 60-second window'
);
select is(
  (select max(file_size_limit)::bigint from storage.buckets
   where id in ('profile-photos', 'vehicle-documents', 'vehicle-images', 'trip-memories', 'voice-messages')),
  5242880::bigint,
  'private bucket upload limits are bounded to five MiB'
);

select * from finish();
rollback;
