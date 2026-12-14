-- Phase 04 profile-photo storage. No client-facing storage.objects policies are created.
-- Upload, read, signed-URL, and delete requests must pass through the authenticated Edge Function.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('profile-photos', 'profile-photos', false, 2097152, array['image/jpeg', 'image/png', 'image/webp'])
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
  using (bucket_id <> 'profile-photos')
  with check (bucket_id <> 'profile-photos');
