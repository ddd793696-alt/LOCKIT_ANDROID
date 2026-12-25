-- Public creator card data is kept separate from private profile bio.
create table if not exists public.lockit_public_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  username text not null default '',
  avatar_url text,
  updated_at timestamptz not null default now()
);

alter table public.lockit_public_profiles enable row level security;
revoke all on table public.lockit_public_profiles from anon, authenticated;
grant select on table public.lockit_public_profiles to anon, authenticated;
grant insert, update on table public.lockit_public_profiles to authenticated;

drop policy if exists "lockit public creator cards read" on public.lockit_public_profiles;
create policy "lockit public creator cards read"
  on public.lockit_public_profiles for select to anon, authenticated using (true);
drop policy if exists "lockit creator writes own public card" on public.lockit_public_profiles;
create policy "lockit creator writes own public card"
  on public.lockit_public_profiles for insert to authenticated
  with check (user_id = (select auth.uid()));
drop policy if exists "lockit creator updates own public card" on public.lockit_public_profiles;
create policy "lockit creator updates own public card"
  on public.lockit_public_profiles for update to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

create index if not exists lockit_share_links_file_id_idx
  on public.lockit_share_links(file_id);
create index if not exists lockit_share_links_owner_id_idx
  on public.lockit_share_links(owner_id);

-- Backfill public display cards for profiles that already exist. Bio is not copied.
insert into public.lockit_public_profiles (user_id, username, avatar_url)
select user_id, username, avatar_url
from public.lockit_profiles
on conflict (user_id) do update
set username = excluded.username,
    avatar_url = excluded.avatar_url,
    updated_at = now();
