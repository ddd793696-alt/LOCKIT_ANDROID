-- LOCKIT public/private files, private storage and expiring share tokens.
create extension if not exists pgcrypto;

create table if not exists public.lockit_files (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users(id) on delete cascade,
  title text not null check (char_length(title) between 1 and 120),
  category text not null check (category in ('video','audio','photo','pdf','document','app')),
  visibility text not null check (visibility in ('public','private')),
  object_path text not null unique,
  mime_type text not null,
  file_size bigint not null check (file_size > 0),
  price_inr integer not null default 0 check (price_inr >= 0),
  expires_at timestamptz,
  created_at timestamptz not null default now(),
  is_active boolean not null default true
);

create index if not exists lockit_files_public_created_idx on public.lockit_files(created_at desc)
  where visibility='public' and is_active=true;
create index if not exists lockit_files_owner_created_idx on public.lockit_files(owner_id,created_at desc);

create table if not exists public.lockit_share_links (
  id uuid primary key default gen_random_uuid(),
  file_id uuid not null references public.lockit_files(id) on delete cascade,
  owner_id uuid not null references auth.users(id) on delete cascade,
  token_hash text not null unique,
  created_at timestamptz not null default now(),
  expires_at timestamptz,
  revoked_at timestamptz
);

alter table public.lockit_files enable row level security;
alter table public.lockit_share_links enable row level security;

drop policy if exists "lockit owner or public feed reads files" on public.lockit_files;
create policy "lockit owner or public feed reads files" on public.lockit_files
for select to anon, authenticated using (
  (auth.uid() is not null and owner_id=(select auth.uid()))
  or (visibility='public' and is_active=true and (expires_at is null or expires_at>now()))
);
drop policy if exists "lockit owner inserts own files" on public.lockit_files;
create policy "lockit owner inserts own files" on public.lockit_files
for insert to authenticated with check (owner_id=(select auth.uid()));
drop policy if exists "lockit owner updates own files" on public.lockit_files;
create policy "lockit owner updates own files" on public.lockit_files
for update to authenticated using (owner_id=(select auth.uid())) with check (owner_id=(select auth.uid()));

drop policy if exists "lockit owner reads own share links" on public.lockit_share_links;
create policy "lockit owner reads own share links" on public.lockit_share_links
for select to authenticated using (owner_id=(select auth.uid()));
drop policy if exists "lockit owner creates own share links" on public.lockit_share_links;
create policy "lockit owner creates own share links" on public.lockit_share_links
for insert to authenticated with check (
  owner_id=(select auth.uid()) and exists (
    select 1 from public.lockit_files f where f.id=file_id and f.owner_id=(select auth.uid())
  )
);
drop policy if exists "lockit owner revokes own share links" on public.lockit_share_links;
create policy "lockit owner revokes own share links" on public.lockit_share_links
for update to authenticated using (owner_id=(select auth.uid())) with check (owner_id=(select auth.uid()));

grant select,insert,update on public.lockit_files to authenticated;
grant select,insert,update on public.lockit_share_links to authenticated;
grant select on public.lockit_files to anon;

insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values ('lockit-files','lockit-files',false,1073741824,array[
 'video/mp4','video/webm','video/quicktime','audio/mpeg','audio/mp4','audio/aac','audio/wav','audio/ogg','audio/flac',
 'image/jpeg','image/png','image/webp','image/heic','application/pdf','text/plain','text/csv','application/rtf',
 'application/msword','application/vnd.openxmlformats-officedocument.wordprocessingml.document','application/vnd.ms-excel',
 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet','application/vnd.ms-powerpoint',
 'application/vnd.openxmlformats-officedocument.presentationml.presentation','application/zip',
 'application/vnd.android.package-archive','application/octet-stream'
]) on conflict(id) do update set public=false,allowed_mime_types=excluded.allowed_mime_types;

drop policy if exists "lockit users upload own folder" on storage.objects;
create policy "lockit users upload own folder" on storage.objects for insert to authenticated
with check (bucket_id='lockit-files' and (storage.foldername(name))[1]=(select auth.uid())::text);
drop policy if exists "lockit users read own objects" on storage.objects;
create policy "lockit users read own objects" on storage.objects for select to authenticated
using (bucket_id='lockit-files' and (storage.foldername(name))[1]=(select auth.uid())::text);
drop policy if exists "lockit users delete own objects" on storage.objects;
create policy "lockit users delete own objects" on storage.objects for delete to authenticated
using (bucket_id='lockit-files' and (storage.foldername(name))[1]=(select auth.uid())::text);
