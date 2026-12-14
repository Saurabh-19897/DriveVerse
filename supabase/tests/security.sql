begin;
select plan(25);

-- The local Supabase image may not include the project-owned hosted event trigger.
-- Install a transaction-scoped fixture when absent, expose the historical ACL,
-- then exercise the same revoke used by the reviewed migration.
do $fixture$
begin
  if to_regprocedure('public.rls_auto_enable()') is null then
    execute $function$
      create function public.rls_auto_enable() returns event_trigger
      language plpgsql
      security definer
      set search_path = pg_catalog
      as $body$
      declare
        cmd record;
        tbl name;
      begin
        for cmd in
          select *
          from pg_event_trigger_ddl_commands()
          where command_tag in ('CREATE TABLE', 'CREATE TABLE AS', 'SELECT INTO')
            and object_type in ('table', 'partitioned table')
        loop
          if cmd.schema_name is not null
             and cmd.schema_name in ('public')
             and cmd.schema_name not in ('pg_catalog', 'information_schema')
             and cmd.schema_name not like 'pg_toast%'
             and cmd.schema_name not like 'pg_temp%' then
            begin
              select c.relname into tbl from pg_catalog.pg_class c where c.oid = cmd.objid;
              execute format('alter table if exists %I.%I enable row level security', cmd.schema_name, tbl);
              raise log 'rls_auto_enable: enabled RLS on %', cmd.object_identity;
            exception
              when others then
                raise log 'rls_auto_enable: failed to enable RLS on %', cmd.object_identity;
            end;
          else
            raise log 'rls_auto_enable: skip % (either system schema or not in enforced list: %.)',
              cmd.object_identity, cmd.schema_name;
          end if;
        end loop;
      end;
      $body$
    $function$;
  end if;

  if not exists (select 1 from pg_event_trigger where evtname = 'ensure_rls') then
    execute $ddl$
      create event trigger ensure_rls
      on ddl_command_end
      when tag in ('CREATE TABLE', 'CREATE TABLE AS', 'SELECT INTO')
      execute function public.rls_auto_enable()
    $ddl$;
  end if;

  execute 'grant execute on function public.rls_auto_enable() to public, anon, authenticated, service_role';
  execute 'revoke execute on function public.rls_auto_enable() from public, anon, authenticated, service_role';
end
$fixture$;

do $probe$
begin
  execute format('create table public.%I (id integer primary key)',
    'pgtap_auto_rls_probe_' || pg_backend_pid());
end
$probe$;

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
  not has_table_privilege('anon', 'public.api_rate_limit_events', 'insert')
    and not has_table_privilege('anon', 'public.api_rate_limit_events', 'update')
    and not has_table_privilege('anon', 'public.api_rate_limit_events', 'delete')
    and not has_table_privilege('authenticated', 'public.api_rate_limit_events', 'insert')
    and not has_table_privilege('authenticated', 'public.api_rate_limit_events', 'update')
    and not has_table_privilege('authenticated', 'public.api_rate_limit_events', 'delete')
    and not has_table_privilege('anon', 'public.api_rate_limit_events', 'truncate')
    and not has_table_privilege('authenticated', 'public.api_rate_limit_events', 'truncate')
    and not has_table_privilege('anon', 'public.api_rate_limit_events', 'references')
    and not has_table_privilege('authenticated', 'public.api_rate_limit_events', 'references')
    and not has_table_privilege('anon', 'public.api_rate_limit_events', 'trigger')
    and not has_table_privilege('authenticated', 'public.api_rate_limit_events', 'trigger'),
  'anonymous and signed-in clients cannot write rate limit rows'
);
select ok(
  not has_table_privilege('service_role', 'public.api_rate_limit_events', 'select')
    and not has_table_privilege('service_role', 'public.api_rate_limit_events', 'insert')
    and not has_table_privilege('service_role', 'public.api_rate_limit_events', 'delete')
    and not has_table_privilege('service_role', 'public.api_rate_limit_events', 'update')
    and not has_table_privilege('service_role', 'public.api_rate_limit_events', 'truncate')
    and not has_table_privilege('service_role', 'public.api_rate_limit_events', 'references')
    and not has_table_privilege('service_role', 'public.api_rate_limit_events', 'trigger'),
  'service_role has no direct table grants on the rate-limit ledger'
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
set local role service_role;
select is(
  public.consume_rate_limit('pgtap-service-role-subject', 'places', 1, 60),
  true,
  'service_role can use the SECURITY DEFINER RPC without direct table grants'
);
reset role;
select ok(
  not has_function_privilege('anon', 'public.rls_auto_enable()', 'execute'),
  'anon has no EXECUTE privilege on the SECURITY DEFINER DDL helper'
);
select ok(
  not has_function_privilege('authenticated', 'public.rls_auto_enable()', 'execute'),
  'authenticated has no EXECUTE privilege on the SECURITY DEFINER DDL helper'
);
select ok(
  not has_function_privilege('service_role', 'public.rls_auto_enable()', 'execute'),
  'service_role does not need direct EXECUTE on the DDL helper'
);
set local role anon;
select throws_ok(
  'select public.rls_auto_enable()',
  '42501',
  'permission denied for function rls_auto_enable',
  'anon direct execution of the DDL helper is denied'
);
reset role;
set local role authenticated;
select throws_ok(
  'select public.rls_auto_enable()',
  '42501',
  'permission denied for function rls_auto_enable',
  'authenticated direct execution of the DDL helper is denied'
);
reset role;
select ok(
  exists (
    select 1
    from pg_event_trigger trigger_row
    join pg_proc function_row on function_row.oid = trigger_row.evtfoid
    where trigger_row.evtname = 'ensure_rls'
      and trigger_row.evtenabled = 'O'
      and function_row.oid = 'public.rls_auto_enable()'::regprocedure
  ),
  'ensure_rls remains enabled and calls the original helper'
);
select ok(
  (select relrowsecurity from pg_class
   where relname = 'pgtap_auto_rls_probe_' || pg_backend_pid()),
  'the event trigger still enables RLS on newly created public tables'
);
select lives_ok(
  format('insert into public.%I (id) values (1)', 'pgtap_auto_rls_probe_' || pg_backend_pid()),
  'ordinary owner database writes continue after the helper ACL change'
);
select results_eq(
  format('select count(*)::bigint from public.%I', 'pgtap_auto_rls_probe_' || pg_backend_pid()),
  $$values (1::bigint)$$,
  'ordinary owner database reads continue after the helper ACL change'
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
   where id = 'profile-photos' and public = false),
  1,
  'the Phase 04 profile-photo bucket is private'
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
   where id = 'profile-photos'),
  2097152::bigint,
  'profile-photo upload limit is two MiB'
);

select * from finish();
rollback;
