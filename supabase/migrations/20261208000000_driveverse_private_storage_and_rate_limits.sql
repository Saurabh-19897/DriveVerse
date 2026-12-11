-- DriveVerse-owned private buckets. No client-facing storage.objects policies are created.
-- Upload, read, signed-URL, and delete requests must pass through the authenticated Edge Function.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('profile-photos', 'profile-photos', false, 2097152, array['image/jpeg', 'image/png', 'image/webp']),
  ('vehicle-documents', 'vehicle-documents', false, 5242880, array['application/pdf', 'image/jpeg', 'image/png', 'image/webp']),
  ('vehicle-images', 'vehicle-images', false, 3145728, array['image/jpeg', 'image/png', 'image/webp']),
  ('trip-memories', 'trip-memories', false, 3145728, array['image/jpeg', 'image/png', 'image/webp']),
  ('voice-messages', 'voice-messages', false, 2097152, array['audio/aac', 'audio/mp4', 'audio/mpeg', 'audio/ogg', 'audio/wav'])
on conflict (id) do update set
  name = excluded.name,
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

-- A restrictive policy keeps these buckets inaccessible to direct client SDK calls,
-- even if a later permissive storage policy is added for another bucket.
drop policy if exists driveverse_private_buckets_require_edge_functions on storage.objects;
create policy driveverse_private_buckets_require_edge_functions
  on storage.objects as restrictive
  for all
  to anon, authenticated
  using (bucket_id not in ('profile-photos', 'vehicle-documents', 'vehicle-images', 'trip-memories', 'voice-messages'))
  with check (bucket_id not in ('profile-photos', 'vehicle-documents', 'vehicle-images', 'trip-memories', 'voice-messages'));

create extension if not exists pgcrypto with schema extensions;

create table if not exists public.api_rate_limit_events (
  event_id bigint generated always as identity primary key,
  subject_hash text not null,
  scope text not null check (scope in ('directions', 'geocoding', 'places', 'directions-minute', 'geocoding-minute', 'places-minute', 'test-notification')),
  requested_at timestamptz not null default clock_timestamp(),
  check (length(subject_hash) = 64)
);

create index if not exists api_rate_limit_events_subject_scope_requested_at_idx
  on public.api_rate_limit_events (subject_hash, scope, requested_at desc);

alter table public.api_rate_limit_events enable row level security;
revoke all on table public.api_rate_limit_events from public, anon, authenticated;
grant select, insert, delete on table public.api_rate_limit_events to service_role;

create or replace function public.consume_rate_limit(
  p_subject text,
  p_scope text,
  p_limit integer,
  p_window_seconds integer
) returns boolean
language plpgsql
security definer
set search_path = pg_catalog, public, extensions
as $function$
declare
  current_count bigint;
  subject_digest text;
  window_started_at timestamptz;
begin
  if p_subject is null or length(p_subject) < 1 or length(p_subject) > 128
     or p_scope is null or p_scope not in ('directions', 'geocoding', 'places', 'directions-minute', 'geocoding-minute', 'places-minute', 'test-notification')
     or p_limit is null or p_limit < 1 or p_limit > 100000
     or p_window_seconds is null or p_window_seconds < 1 or p_window_seconds > 86400 then
    return false;
  end if;

  subject_digest := encode(extensions.digest(convert_to(p_subject, 'UTF8'), 'sha256'), 'hex');

  -- Serialize each subject/scope pair so concurrent calls cannot pass the same cap together.
  perform pg_advisory_xact_lock(hashtextextended(subject_digest || ':' || p_scope, 0));
  window_started_at := clock_timestamp() - make_interval(secs => p_window_seconds);

  -- Supported windows are at most 24 hours, so older events can be pruned safely.
  delete from public.api_rate_limit_events
    where requested_at < clock_timestamp() - interval '24 hours';

  select count(*) into current_count
    from public.api_rate_limit_events
    where subject_hash = subject_digest
      and scope = p_scope
      and requested_at > window_started_at;

  if current_count >= p_limit then
    return false;
  end if;

  insert into public.api_rate_limit_events (subject_hash, scope)
  values (subject_digest, p_scope);
  return true;
end;
$function$;

revoke all on function public.consume_rate_limit(text, text, integer, integer) from public, anon, authenticated;
grant execute on function public.consume_rate_limit(text, text, integer, integer) to service_role;
