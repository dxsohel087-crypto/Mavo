-- MAVO core schema. Apply to a fresh Supabase PostgreSQL project.
create extension if not exists pgcrypto;

create type public.account_role as enum ('buyer','seller','admin');
create type public.seller_application_status as enum ('pending_payment','under_review','approved','rejected');
create type public.product_post_type as enum ('photo','video');
create type public.product_status as enum ('draft','active','paused','rejected','archived');
create type public.order_status as enum ('pending_payment','payment_processing','confirmed','accepted','processing','ready_for_delivery','shipped','delivered','cancelled','return_requested','returned','refunded');

create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  first_name text not null default '',
  last_name text not null default '',
  preferred_language text not null default 'bn' check (preferred_language in ('bn','en')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.profile_private_contacts (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  phone text,
  updated_at timestamptz not null default now()
);

create table public.user_roles (
  user_id uuid not null references public.profiles(id) on delete cascade,
  role public.account_role not null default 'buyer',
  created_at timestamptz not null default now(),
  primary key (user_id, role)
);

create table public.seller_applications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  business_name text not null,
  contact_phone text not null,
  district text not null,
  status public.seller_application_status not null default 'pending_payment',
  verification_fee_bdt integer not null default 99 check (verification_fee_bdt = 99),
  payment_reference text,
  reviewed_by uuid references public.profiles(id),
  reviewed_at timestamptz,
  rejection_reason text,
  created_at timestamptz not null default now()
);

create table public.stores (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null unique references public.profiles(id) on delete cascade,
  name text not null,
  slug text not null unique,
  description text not null default '',
  district text,
  logo_url text,
  cover_url text,
  is_verified boolean not null default false,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create table public.categories (
  id uuid primary key default gen_random_uuid(),
  parent_id uuid references public.categories(id),
  name_en text not null,
  name_bn text not null,
  slug text not null unique,
  sort_order integer not null default 0,
  is_active boolean not null default true
);

create table public.products (
  id uuid primary key default gen_random_uuid(),
  store_id uuid not null references public.stores(id) on delete cascade,
  name text not null,
  description text not null default '',
  category_id uuid references public.categories(id),
  post_type public.product_post_type not null,
  selling_price_bdt numeric(12,2) not null check (selling_price_bdt > 0),
  stock_quantity integer not null default 0 check (stock_quantity >= 0),
  sku text,
  status public.product_status not null default 'draft',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Seller-only cost data is isolated so public product reads cannot expose it.
create table public.seller_product_costs (
  product_id uuid primary key references public.products(id) on delete cascade,
  cost_price_bdt numeric(12,2) not null check (cost_price_bdt >= 0),
  updated_at timestamptz not null default now()
);

create table public.product_media (
  id uuid primary key default gen_random_uuid(),
  product_id uuid not null references public.products(id) on delete cascade,
  media_url text not null,
  media_kind public.product_post_type not null,
  sort_order integer not null default 0
);

create table public.product_variants (
  id uuid primary key default gen_random_uuid(),
  product_id uuid not null references public.products(id) on delete cascade,
  label text not null,
  value text not null,
  price_delta_bdt numeric(12,2) not null default 0,
  stock_quantity integer not null default 0 check (stock_quantity >= 0)
);

create table public.saved_stores (
  user_id uuid not null references public.profiles(id) on delete cascade,
  store_id uuid not null references public.stores(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, store_id)
);

create table public.wishlists (
  user_id uuid not null references public.profiles(id) on delete cascade,
  product_id uuid not null references public.products(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, product_id)
);

create table public.addresses (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  recipient_name text not null,
  phone text not null,
  division text not null,
  district text not null,
  upazila text not null,
  union_or_area text,
  address_line text not null,
  postal_code text,
  is_default boolean not null default false,
  created_at timestamptz not null default now()
);

create table public.orders (
  id uuid primary key default gen_random_uuid(),
  buyer_id uuid not null references public.profiles(id),
  store_id uuid not null references public.stores(id),
  address_id uuid references public.addresses(id),
  status public.order_status not null default 'pending_payment',
  subtotal_bdt numeric(12,2) not null check (subtotal_bdt >= 0),
  delivery_fee_bdt numeric(12,2) not null check (delivery_fee_bdt >= 0),
  product_payment_method text check (product_payment_method in ('online','cod')),
  delivery_payment_status text not null default 'unpaid' check (delivery_payment_status in ('unpaid','pending','paid','failed','refunded')),
  total_bdt numeric(12,2) not null check (total_bdt >= 0),
  created_at timestamptz not null default now()
);

create table public.order_items (
  id uuid primary key default gen_random_uuid(),
  order_id uuid not null references public.orders(id) on delete cascade,
  product_id uuid not null references public.products(id),
  product_name_snapshot text not null,
  unit_price_bdt numeric(12,2) not null check (unit_price_bdt > 0),
  quantity integer not null check (quantity > 0),
  line_total_bdt numeric(12,2) not null check (line_total_bdt >= 0)
);

create table public.payments (
  id uuid primary key default gen_random_uuid(),
  order_id uuid references public.orders(id) on delete set null,
  user_id uuid not null references public.profiles(id),
  provider text not null check (provider in ('sslcommerz','bkash','nagad','manual')),
  purpose text not null check (purpose in ('delivery_fee','products','seller_verification','refund')),
  amount_bdt numeric(12,2) not null check (amount_bdt > 0),
  status text not null default 'pending' check (status in ('pending','processing','paid','failed','refunded')),
  provider_transaction_id text unique,
  created_at timestamptz not null default now()
);

create table public.conversations (
  id uuid primary key default gen_random_uuid(),
  buyer_id uuid not null references public.profiles(id),
  seller_id uuid not null references public.profiles(id),
  product_id uuid references public.products(id),
  created_at timestamptz not null default now(),
  unique (buyer_id, seller_id, product_id)
);

create table public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id uuid not null references public.profiles(id),
  body text not null check (char_length(body) between 1 and 5000),
  is_automatic boolean not null default false,
  read_at timestamptz,
  created_at timestamptz not null default now()
);

create table public.reviews (
  id uuid primary key default gen_random_uuid(),
  product_id uuid not null references public.products(id),
  buyer_id uuid not null references public.profiles(id),
  order_id uuid not null references public.orders(id),
  rating integer not null check (rating between 1 and 5),
  body text not null default '',
  created_at timestamptz not null default now(),
  unique (buyer_id, product_id, order_id)
);

create table public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  title text not null,
  body text not null,
  read_at timestamptz,
  created_at timestamptz not null default now()
);

create table public.complaints (
  id uuid primary key default gen_random_uuid(),
  opened_by uuid not null references public.profiles(id),
  order_id uuid references public.orders(id),
  subject text not null,
  description text not null,
  status text not null default 'open' check (status in ('open','under_review','waiting_for_response','resolved','closed')),
  created_at timestamptz not null default now()
);

create table public.audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid references public.profiles(id),
  action text not null,
  entity_type text not null,
  entity_id uuid,
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

-- Automatically create a buyer profile and buyer role after Google OAuth signup.
create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = public
as $$
begin
  insert into public.profiles (id, first_name, last_name)
  values (
    new.id,
    coalesce(new.raw_user_meta_data ->> 'given_name', ''),
    coalesce(new.raw_user_meta_data ->> 'family_name', '')
  ) on conflict (id) do nothing;
  insert into public.user_roles (user_id, role)
  values (new.id, 'buyer') on conflict do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();

create index products_store_status_idx on public.products(store_id, status);
create index products_category_idx on public.products(category_id);
create index orders_buyer_created_idx on public.orders(buyer_id, created_at desc);
create index messages_conversation_created_idx on public.messages(conversation_id, created_at);

create or replace function public.has_role(required_role public.account_role)
returns boolean language sql stable security definer set search_path = public
as $$ select exists (select 1 from public.user_roles where user_id = auth.uid() and role = required_role); $$;

create or replace function public.is_store_owner(target_store uuid)
returns boolean language sql stable security definer set search_path = public
as $$ select exists (select 1 from public.stores where id = target_store and owner_id = auth.uid()); $$;

alter table public.profiles enable row level security;
alter table public.user_roles enable row level security;
alter table public.profile_private_contacts enable row level security;
alter table public.seller_applications enable row level security;
alter table public.stores enable row level security;
alter table public.categories enable row level security;
alter table public.products enable row level security;
alter table public.product_media enable row level security;
alter table public.seller_product_costs enable row level security;
alter table public.product_variants enable row level security;
alter table public.product_variants enable row level security;
alter table public.saved_stores enable row level security;
alter table public.wishlists enable row level security;
alter table public.addresses enable row level security;
alter table public.orders enable row level security;
alter table public.order_items enable row level security;
alter table public.payments enable row level security;
alter table public.conversations enable row level security;
alter table public.messages enable row level security;
alter table public.reviews enable row level security;
alter table public.notifications enable row level security;
alter table public.complaints enable row level security;
alter table public.audit_logs enable row level security;

create policy "profiles readable by signed-in users" on public.profiles for select to authenticated using (true);
create policy "users update own profile" on public.profiles for update to authenticated using (id = auth.uid()) with check (id = auth.uid());
create policy "users create own profile" on public.profiles for insert to authenticated with check (id = auth.uid());
create policy "users manage own private contact" on public.profile_private_contacts for all to authenticated using (user_id = auth.uid() or public.has_role('admin')) with check (user_id = auth.uid() or public.has_role('admin'));
create policy "users read own roles" on public.user_roles for select to authenticated using (user_id = auth.uid() or public.has_role('admin'));
create policy "public read active stores" on public.stores for select using (is_active = true or owner_id = auth.uid() or public.has_role('admin'));
create policy "owners create store" on public.stores for insert to authenticated with check (owner_id = auth.uid() and exists (select 1 from public.user_roles r where r.user_id = auth.uid() and r.role = 'seller'));
create policy "owners update store" on public.stores for update to authenticated using (owner_id = auth.uid() or public.has_role('admin')) with check (owner_id = auth.uid() or public.has_role('admin'));
create policy "public read categories" on public.categories for select using (is_active = true or public.has_role('admin'));
create policy "public read active products" on public.products for select using (status = 'active' or public.is_store_owner(store_id) or public.has_role('admin'));
create policy "owners manage products" on public.products for all to authenticated using (public.is_store_owner(store_id) or public.has_role('admin')) with check (public.is_store_owner(store_id) or public.has_role('admin'));
create policy "seller cost visible only to owner or admin" on public.seller_product_costs for select to authenticated using (exists(select 1 from public.products p where p.id = product_id and (public.is_store_owner(p.store_id) or public.has_role('admin'))));
create policy "seller manages own product costs" on public.seller_product_costs for all to authenticated using (exists(select 1 from public.products p where p.id = product_id and public.is_store_owner(p.store_id))) with check (exists(select 1 from public.products p where p.id = product_id and public.is_store_owner(p.store_id)));
create policy "owners manage variants" on public.product_variants for all to authenticated using (exists(select 1 from public.products p where p.id = product_id and (public.is_store_owner(p.store_id) or public.has_role('admin')))) with check (exists(select 1 from public.products p where p.id = product_id and (public.is_store_owner(p.store_id) or public.has_role('admin'))));
create policy "media follows product visibility" on public.product_media for select using (exists(select 1 from public.products p where p.id = product_id and (p.status = 'active' or public.is_store_owner(p.store_id) or public.has_role('admin'))));
create policy "owners manage media" on public.product_media for all to authenticated using (exists(select 1 from public.products p where p.id = product_id and (public.is_store_owner(p.store_id) or public.has_role('admin')))) with check (exists(select 1 from public.products p where p.id = product_id and (public.is_store_owner(p.store_id) or public.has_role('admin'))));
create policy "users manage own wishlist" on public.wishlists for all to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy "users manage saved stores" on public.saved_stores for all to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy "users manage own addresses" on public.addresses for all to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy "buyers and sellers read related orders" on public.orders for select to authenticated using (buyer_id = auth.uid() or public.is_store_owner(store_id) or public.has_role('admin'));
create policy "buyers read order items" on public.order_items for select to authenticated using (exists(select 1 from public.orders o where o.id = order_id and (o.buyer_id = auth.uid() or public.is_store_owner(o.store_id) or public.has_role('admin'))));
create policy "users read own payments" on public.payments for select to authenticated using (user_id = auth.uid() or public.has_role('admin'));
create policy "participants read conversations" on public.conversations for select to authenticated using (buyer_id = auth.uid() or seller_id = auth.uid() or public.has_role('admin'));
create policy "participants read messages" on public.messages for select to authenticated using (exists(select 1 from public.conversations c where c.id = conversation_id and (c.buyer_id = auth.uid() or c.seller_id = auth.uid() or public.has_role('admin'))));
create policy "participants send messages" on public.messages for insert to authenticated with check (sender_id = auth.uid() and exists(select 1 from public.conversations c where c.id = conversation_id and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())));
create policy "public read reviews" on public.reviews for select using (true);
create policy "users read own notifications" on public.notifications for select to authenticated using (user_id = auth.uid());
create policy "users update own notifications" on public.notifications for update to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy "users read own applications" on public.seller_applications for select to authenticated using (user_id = auth.uid() or public.has_role('admin'));
create policy "users submit own application" on public.seller_applications for insert to authenticated with check (user_id = auth.uid());
create policy "users read own complaints" on public.complaints for select to authenticated using (opened_by = auth.uid() or public.has_role('admin'));
create policy "users submit own complaints" on public.complaints for insert to authenticated with check (opened_by = auth.uid());
create policy "admin audit access" on public.audit_logs for select to authenticated using (public.has_role('admin'));

-- Sensitive writes (payments, order creation/status transitions, seller approval, admin role assignment,
-- and cost-price access) must be implemented through trusted Edge Functions before launch.
