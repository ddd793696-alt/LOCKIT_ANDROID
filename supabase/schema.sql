-- LOCKIT initial schema. Review in a separate Supabase project before running.
-- Admin authorization is based on trusted app_metadata JWT claims, never user-editable user_metadata.
create extension if not exists pgcrypto;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text,
  avatar_url text,
  account_status text not null default 'active' check (account_status in ('active','banned')),
  ban_reason text,
  banned_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.locked_contents (
  id uuid primary key default gen_random_uuid(),
  creator_id uuid not null references public.profiles(id) on delete restrict,
  title text not null check (char_length(title) between 1 and 100),
  description text,
  category text not null check (category in ('video','music','document','zip','other')),
  price_paise bigint not null check (price_paise > 0),
  original_object_path text not null,
  preview_object_path text,
  status text not null default 'draft' check (status in ('draft','published','expired','removed')),
  expires_at timestamptz not null,
  created_at timestamptz not null default now(),
  deleted_at timestamptz,
  constraint expiry_max_five_days check (expires_at <= created_at + interval '5 days')
);

create table if not exists public.purchases (
  id uuid primary key default gen_random_uuid(),
  buyer_id uuid not null references public.profiles(id) on delete restrict,
  content_id uuid not null references public.locked_contents(id) on delete restrict,
  payment_id uuid unique,
  amount_paise bigint not null check (amount_paise > 0),
  status text not null default 'pending' check (status in ('pending','paid','failed','refunded')),
  purchased_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.payment_transactions (
  id uuid primary key default gen_random_uuid(),
  gateway text not null,
  gateway_order_id text unique,
  gateway_payment_id text unique,
  buyer_id uuid not null references public.profiles(id) on delete restrict,
  content_id uuid not null references public.locked_contents(id) on delete restrict,
  amount_paise bigint not null,
  status text not null default 'created' check (status in ('created','pending','success','failed','refunded')),
  gateway_payload jsonb,
  verified_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.commission_settings (
  id boolean primary key default true check (id),
  commission_bps integer not null default 500 check (commission_bps between 0 and 5000),
  updated_at timestamptz not null default now()
);
insert into public.commission_settings(id, commission_bps) values (true, 500) on conflict (id) do nothing;

create table if not exists public.creator_ledger (
  id uuid primary key default gen_random_uuid(),
  creator_id uuid not null references public.profiles(id) on delete restrict,
  purchase_id uuid not null references public.purchases(id) on delete restrict,
  gross_paise bigint not null,
  platform_fee_paise bigint not null,
  creator_net_paise bigint not null,
  status text not null default 'pending' check (status in ('pending','payable','paid','reversed')),
  created_at timestamptz not null default now(),
  unique(purchase_id)
);

create table if not exists public.admin_audit_logs (
  id uuid primary key default gen_random_uuid(),
  admin_id uuid not null references auth.users(id) on delete restrict,
  action text not null,
  target_user_id uuid references auth.users(id) on delete set null,
  target_content_id uuid references public.locked_contents(id) on delete set null,
  reason text,
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create index if not exists locked_contents_creator_idx on public.locked_contents(creator_id);
create index if not exists locked_contents_expiry_idx on public.locked_contents(expires_at) where status = 'published';
create index if not exists purchases_buyer_idx on public.purchases(buyer_id);
create index if not exists payment_transactions_status_idx on public.payment_transactions(status);

alter table public.profiles enable row level security;
alter table public.locked_contents enable row level security;
alter table public.purchases enable row level security;
alter table public.payment_transactions enable row level security;
alter table public.commission_settings enable row level security;
alter table public.creator_ledger enable row level security;
alter table public.admin_audit_logs enable row level security;

-- Helper checks only trusted app_metadata. Assign admin role only from trusted server/dashboard.
create or replace function public.is_lockit_admin()
returns boolean
language sql stable
as $$
  select coalesce((auth.jwt() -> 'app_metadata' ->> 'role') = 'lockit_admin', false);
$$;

create policy "profiles read own or admin" on public.profiles
for select to authenticated
using (id = (select auth.uid()) or public.is_lockit_admin());

-- Users may edit only display_name/avatar_url. They cannot self-unban or assign roles.
grant update (display_name, avatar_url) on public.profiles to authenticated;
create policy "profiles update own safe fields" on public.profiles
for update to authenticated
using (id = (select auth.uid()) and account_status = 'active')
with check (id = (select auth.uid()) and account_status = 'active');

-- Private-by-default: content rows are never exposed as a public marketplace feed.
-- Creators can see their own records; admins can moderate all records.
create policy "creator or admin reads content" on public.locked_contents
for select to authenticated
using (creator_id = (select auth.uid()) or public.is_lockit_admin());

-- Share tokens are random, high-entropy bearer tokens. Store only SHA-256 hashes.
-- The recipient must go through a trusted Edge Function which validates token,
-- expiry and any purchase/recipient rules before issuing a short-lived signed URL.
create table if not exists public.private_share_links (
  id uuid primary key default gen_random_uuid(),
  content_id uuid not null references public.locked_contents(id) on delete cascade,
  creator_id uuid not null references public.profiles(id) on delete restrict,
  token_hash text not null unique,
  expires_at timestamptz not null,
  revoked_at timestamptz,
  created_at timestamptz not null default now(),
  constraint share_expiry_max_five_days check (expires_at <= created_at + interval '5 days')
);
create index if not exists private_share_links_expiry_idx
  on public.private_share_links(expires_at) where revoked_at is null;
alter table public.private_share_links enable row level security;
create policy "creator reads own private links" on public.private_share_links
for select to authenticated
using (creator_id = (select auth.uid()) or public.is_lockit_admin());
-- No client insert/update/delete policy: trusted Edge Functions manage tokens.

create policy "creator insert own content" on public.locked_contents
for insert to authenticated
with check (
  creator_id = (select auth.uid())
  and status = 'draft'
  and exists (
    select 1 from public.profiles p
    where p.id = (select auth.uid()) and p.account_status = 'active'
  )
);

create policy "creator update own content" on public.locked_contents
for update to authenticated
using (creator_id = (select auth.uid()) and status in ('draft','published'))
with check (
  creator_id = (select auth.uid())
  and exists (
    select 1 from public.profiles p
    where p.id = (select auth.uid()) and p.account_status = 'active'
  )
);

create policy "buyer reads own purchases or admin" on public.purchases
for select to authenticated
using (buyer_id = (select auth.uid()) or public.is_lockit_admin());

create policy "creator reads own ledger or admin" on public.creator_ledger
for select to authenticated
using (creator_id = (select auth.uid()) or public.is_lockit_admin());

create policy "admin reads transactions" on public.payment_transactions
for select to authenticated
using (public.is_lockit_admin());

create policy "admin reads commission settings" on public.commission_settings
for select to authenticated
using (public.is_lockit_admin());

create policy "admin updates commission settings" on public.commission_settings
for update to authenticated
using (public.is_lockit_admin())
with check (public.is_lockit_admin());

create policy "admin reads audit logs" on public.admin_audit_logs
for select to authenticated
using (public.is_lockit_admin());

-- Deliberately NO client INSERT/UPDATE policies for purchases, payment_transactions,
-- creator_ledger, or admin_audit_logs. Trusted Edge Functions/webhooks must write them.
-- Storage bucket policies are to be added after bucket names and upload flow are finalized.
