-- Product media storage for MAVO sellers.
-- Apply after 0005_product_messaging.sql.

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'product-media',
  'product-media',
  true,
  52428800,
  array[
    'image/jpeg',
    'image/png',
    'image/webp',
    'image/gif',
    'video/mp4',
    'video/quicktime',
    'video/webm'
  ]
)
on conflict (id) do update
set public = true,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "MAVO sellers upload own product media" on storage.objects;
create policy "MAVO sellers upload own product media"
on storage.objects
for insert
to authenticated
with check (
  bucket_id = 'product-media'
  and (storage.foldername(name))[1] = auth.uid()::text
);

drop policy if exists "MAVO sellers update own product media" on storage.objects;
create policy "MAVO sellers update own product media"
on storage.objects
for update
to authenticated
using (
  bucket_id = 'product-media'
  and (storage.foldername(name))[1] = auth.uid()::text
)
with check (
  bucket_id = 'product-media'
  and (storage.foldername(name))[1] = auth.uid()::text
);

drop policy if exists "MAVO sellers delete own product media" on storage.objects;
create policy "MAVO sellers delete own product media"
on storage.objects
for delete
to authenticated
using (
  bucket_id = 'product-media'
  and (storage.foldername(name))[1] = auth.uid()::text
);
