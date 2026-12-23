-- LOCKIT 1.1.0: owner profile and persistent share URL history.
alter table public.lockit_files add column if not exists share_url text;
create table if not exists public.lockit_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  username text not null default '',
  bio text not null default '',
  avatar_url text,
  updated_at timestamptz not null default now()
);
alter table public.lockit_profiles enable row level security;
drop policy if exists "lockit profile owner read" on public.lockit_profiles;
create policy "lockit profile owner read" on public.lockit_profiles for select to authenticated using (user_id = (select auth.uid()));
drop policy if exists "lockit profile owner insert" on public.lockit_profiles;
create policy "lockit profile owner insert" on public.lockit_profiles for insert to authenticated with check (user_id = (select auth.uid()));
drop policy if exists "lockit profile owner update" on public.lockit_profiles;
create policy "lockit profile owner update" on public.lockit_profiles for update to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
grant select, insert, update on public.lockit_profiles to authenticated;
grant select, update, delete on public.lockit_files to authenticated;
grant select, update on public.lockit_share_links to authenticated;
drop policy if exists "lockit owner deletes own files" on public.lockit_files;
create policy "lockit owner deletes own files" on public.lockit_files for delete to authenticated using (owner_id = (select auth.uid()));

insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('lockit-avatars','lockit-avatars',true,5242880,array['image/jpeg','image/png','image/webp'])
on conflict(id) do update set public=true,file_size_limit=5242880,allowed_mime_types=excluded.allowed_mime_types;
drop policy if exists "lockit avatar public read" on storage.objects;
create policy "lockit avatar public read" on storage.objects for select to anon, authenticated using(bucket_id='lockit-avatars');
drop policy if exists "lockit avatar owner insert" on storage.objects;
create policy "lockit avatar owner insert" on storage.objects for insert to authenticated with check(bucket_id='lockit-avatars' and (storage.foldername(name))[1]=(select auth.uid())::text);
drop policy if exists "lockit avatar owner update" on storage.objects;
create policy "lockit avatar owner update" on storage.objects for update to authenticated using(bucket_id='lockit-avatars' and (storage.foldername(name))[1]=(select auth.uid())::text) with check(bucket_id='lockit-avatars' and (storage.foldername(name))[1]=(select auth.uid())::text);
drop policy if exists "lockit avatar owner delete" on storage.objects;
create policy "lockit avatar owner delete" on storage.objects for delete to authenticated using(bucket_id='lockit-avatars' and (storage.foldername(name))[1]=(select auth.uid())::text);
