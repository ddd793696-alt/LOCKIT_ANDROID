-- Allow public discovery cards to show creator display names and avatar URLs.
-- Profile writes remain owner-only under the existing insert/update policies.
drop policy if exists "lockit profile public discovery read" on public.lockit_profiles;
create policy "lockit profile public discovery read"
on public.lockit_profiles for select to anon, authenticated
using (true);
grant select on public.lockit_profiles to anon, authenticated;
