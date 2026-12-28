-- MAVO marketplace hardening and transactional checkout.
-- Apply after 0001_marketplace_core.sql. Run on Supabase PostgreSQL.

create table if not exists public.cart_items (
  user_id uuid not null references public.profiles(id) on delete cascade,
  product_id uuid not null references public.products(id) on delete cascade,
  quantity integer not null check (quantity between 1 and 99),
  updated_at timestamptz not null default now(),
  primary key (user_id, product_id)
);

create table if not exists public.seller_auto_replies (
  store_id uuid primary key references public.stores(id) on delete cascade,
  enabled boolean not null default false,
  message text not null default 'Thank you for contacting our store. We will reply soon.'
    check (char_length(message) between 1 and 1000),
  updated_at timestamptz not null default now()
);

alter table public.product_media
  add column if not exists duration_seconds integer;
alter table public.product_media
  drop constraint if exists product_media_duration_check;
alter table public.product_media
  add constraint product_media_duration_check
  check (duration_seconds is null or duration_seconds between 1 and 30);

create or replace function public.validate_product_publish()
returns trigger language plpgsql set search_path = public
as $$
declare
  media_count integer;
  photo_count integer;
  video_count integer;
  video_duration integer;
begin
  if new.status = 'active' then
    select count(*),
           count(*) filter (where media_kind = 'photo'),
           count(*) filter (where media_kind = 'video'),
           max(duration_seconds) filter (where media_kind = 'video')
      into media_count, photo_count, video_count, video_duration
      from public.product_media where product_id = new.id;

    if new.post_type = 'photo' and (photo_count < 1 or photo_count > 5 or video_count <> 0) then
      raise exception 'Publish a photo listing with 1 to 5 photos only.';
    end if;
    if new.post_type = 'video' and (video_count <> 1 or photo_count <> 0 or video_duration is null or video_duration > 30) then
      raise exception 'Publish a video listing with exactly one video up to 30 seconds.';
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists product_publish_media_guard on public.products;
create trigger product_publish_media_guard
  before insert or update of status, post_type on public.products
  for each row execute function public.validate_product_publish();

create index if not exists cart_items_user_idx on public.cart_items(user_id);
create index if not exists notifications_user_created_idx on public.notifications(user_id, created_at desc);
create index if not exists conversations_buyer_idx on public.conversations(buyer_id, created_at desc);
create index if not exists conversations_seller_idx on public.conversations(seller_id, created_at desc);
create index if not exists payments_user_created_idx on public.payments(user_id, created_at desc);

alter table public.cart_items enable row level security;
alter table public.seller_auto_replies enable row level security;

create policy "users manage their own cart"
  on public.cart_items for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

create policy "public read enabled store auto replies"
  on public.seller_auto_replies for select
  using (enabled = true or public.is_store_owner(store_id) or public.has_role('admin'));

create policy "store owners manage auto replies"
  on public.seller_auto_replies for all to authenticated
  using (public.is_store_owner(store_id) or public.has_role('admin'))
  with check (public.is_store_owner(store_id) or public.has_role('admin'));

-- A product may contain either 1-5 photos or exactly one video, never a mixture.
create or replace function public.validate_product_media_set()
returns trigger language plpgsql set search_path = public
as $$
declare
  target_product uuid;
  target_type public.product_post_type;
  media_count integer;
  photo_count integer;
  video_count integer;
begin
  target_product := coalesce(new.product_id, old.product_id);
  select post_type into target_type from public.products where id = target_product;
  if not found then return null; end if;

  select count(*),
         count(*) filter (where media_kind = 'photo'),
         count(*) filter (where media_kind = 'video')
    into media_count, photo_count, video_count
    from public.product_media where product_id = target_product;

  if target_type = 'photo' and (video_count > 0 or photo_count > 5) then
    raise exception 'Photo listings must contain up to five photos and no video.';
  end if;
  if target_type = 'video' and (video_count > 1 or photo_count > 0) then
    raise exception 'Video listings must contain exactly one video and no photos.';
  end if;
  return null;
end;
$$;

drop trigger if exists product_media_set_guard on public.product_media;
create constraint trigger product_media_set_guard
  after insert or update or delete on public.product_media
  deferrable initially deferred
  for each row execute function public.validate_product_media_set();

-- Never let a normal user grant themselves seller/admin privileges.
create or replace function public.protect_user_role_changes()
returns trigger language plpgsql security definer set search_path = public
as $$
begin
  if auth.uid() is not null and not public.has_role('admin') then
    raise exception 'Only an administrator may change account roles.';
  end if;
  if tg_op = 'DELETE' then return old; end if;
  return new;
end;
$$;

drop trigger if exists protect_user_roles on public.user_roles;
create trigger protect_user_roles
  before insert or update or delete on public.user_roles
  for each row execute function public.protect_user_role_changes();

-- Create one order per seller in a single transaction. Prices and stock are read
-- from the database; client-supplied prices are never accepted.
create or replace function public.create_checkout_orders(
  p_address_id uuid,
  p_items jsonb,
  p_payment_method text default 'cod'
)
returns table(order_id uuid, store_id uuid, subtotal_bdt numeric, delivery_fee_bdt numeric, total_bdt numeric)
language plpgsql security definer set search_path = public
as $$
declare
  v_buyer uuid := auth.uid();
  v_store record;
  v_item record;
  v_order_id uuid;
  v_subtotal numeric(12,2);
  v_delivery numeric(12,2);
  v_total numeric(12,2);
  v_count integer;
  v_unique_count integer;
begin
  if v_buyer is null then raise exception 'Sign in is required.'; end if;
  if p_payment_method not in ('online','cod') then raise exception 'Unsupported payment method.'; end if;
  if jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items) = 0 then
    raise exception 'Your cart is empty.';
  end if;
  if not exists (select 1 from public.addresses a where a.id = p_address_id and a.user_id = v_buyer) then
    raise exception 'Select one of your saved delivery addresses.';
  end if;

  select count(*), count(distinct x.product_id)
    into v_count, v_unique_count
    from jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer);
  if v_count = 0 or v_count <> v_unique_count then
    raise exception 'Cart items are invalid or duplicated.';
  end if;
  if exists (
    select 1 from jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer)
    where x.product_id is null or x.quantity is null or x.quantity < 1 or x.quantity > 99
  ) then raise exception 'Each quantity must be between 1 and 99.'; end if;

  -- Lock every requested product in a stable order before checking stock.
  perform p.id
    from public.products p
    join jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer) on x.product_id = p.id
    order by p.id
    for update of p;

  if (select count(*) from jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer))
     <> (select count(*) from public.products p
         join jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer) on x.product_id = p.id
         where p.status = 'active' and p.stock_quantity >= x.quantity
           and exists (select 1 from public.stores s where s.id = p.store_id and s.is_active)) then
    raise exception 'A product is unavailable or does not have enough stock.';
  end if;

  for v_store in
    select distinct p.store_id
    from public.products p
    join jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer) on x.product_id = p.id
    order by p.store_id
  loop
    select coalesce(sum(p.selling_price_bdt * x.quantity),0)
      into v_subtotal
      from public.products p
      join jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer) on x.product_id = p.id
      where p.store_id = v_store.store_id;

    v_delivery := case when v_subtotal >= 2000 then 0 else 60 end;
    v_total := v_subtotal + v_delivery;

    insert into public.orders(
      buyer_id, store_id, address_id, status, subtotal_bdt,
      delivery_fee_bdt, product_payment_method, delivery_payment_status, total_bdt
    ) values (
      v_buyer, v_store.store_id, p_address_id,
      case when p_payment_method = 'cod' then 'confirmed'::public.order_status
           else 'pending_payment'::public.order_status end,
      v_subtotal, v_delivery, p_payment_method, 'unpaid', v_total
    ) returning id into v_order_id;

    for v_item in
      select p.id, p.name, p.selling_price_bdt, x.quantity
      from public.products p
      join jsonb_to_recordset(p_items) as x(product_id uuid, quantity integer) on x.product_id = p.id
      where p.store_id = v_store.store_id
      order by p.id
    loop
      insert into public.order_items(
        order_id, product_id, product_name_snapshot, unit_price_bdt, quantity, line_total_bdt
      ) values (
        v_order_id, v_item.id, v_item.name, v_item.selling_price_bdt,
        v_item.quantity, v_item.selling_price_bdt * v_item.quantity
      );
      update public.products set stock_quantity = stock_quantity - v_item.quantity,
        updated_at = now() where id = v_item.id;
    end loop;

    order_id := v_order_id;
    store_id := v_store.store_id;
    subtotal_bdt := v_subtotal;
    delivery_fee_bdt := v_delivery;
    total_bdt := v_total;
    return next;
  end loop;

  delete from public.cart_items where user_id = v_buyer;
end;
$$;

revoke all on function public.create_checkout_orders(uuid,jsonb,text) from public, anon;
grant execute on function public.create_checkout_orders(uuid,jsonb,text) to authenticated;

-- Only an admin can approve a seller. The ৳99 payment must already be verified
-- by a trusted payment webhook/service before this function can succeed.
create or replace function public.admin_approve_seller(p_application_id uuid)
returns uuid language plpgsql security definer set search_path = public
as $$
declare
  app public.seller_applications%rowtype;
  new_store_id uuid;
  new_slug text;
begin
  if not public.has_role('admin') then raise exception 'Administrator access required.'; end if;
  select * into app from public.seller_applications
    where id = p_application_id for update;
  if not found then raise exception 'Seller application not found.'; end if;
  if app.status not in ('under_review','pending_payment') then
    raise exception 'This application cannot be approved in its current state.';
  end if;
  if not exists (
    select 1 from public.payments p
    where p.user_id = app.user_id and p.purpose = 'seller_verification'
      and p.status = 'paid' and p.amount_bdt = 99
  ) then raise exception 'Verified ৳99 seller verification payment is required.'; end if;

  insert into public.user_roles(user_id, role)
    values (app.user_id, 'seller') on conflict do nothing;

  new_slug := trim(both '-' from regexp_replace(lower(app.business_name), '[^a-z0-9]+', '-', 'g'));
  new_slug := coalesce(nullif(new_slug,''), 'store') || '-' || substr(replace(gen_random_uuid()::text,'-',''),1,8);
  insert into public.stores(owner_id, name, slug, district, is_verified)
    values (app.user_id, app.business_name, new_slug, app.district, true)
    on conflict (owner_id) do update set name = excluded.name, district = excluded.district
    returning id into new_store_id;

  update public.seller_applications
    set status = 'approved', reviewed_by = auth.uid(), reviewed_at = now()
    where id = p_application_id;
  insert into public.notifications(user_id, title, body)
    values (app.user_id, 'Seller application approved', 'Your MAVO seller account is now active.');
  return new_store_id;
end;
$$;

revoke all on function public.admin_approve_seller(uuid) from public, anon, authenticated;
grant execute on function public.admin_approve_seller(uuid) to authenticated;

-- Controlled order state transitions: clients cannot write order status directly.
create or replace function public.transition_order_status(p_order_id uuid, p_new_status public.order_status)
returns public.order_status language plpgsql security definer set search_path = public
as $$
declare
  v_order public.orders%rowtype;
  v_allowed boolean := false;
  v_actor uuid := auth.uid();
  v_message text;
begin
  if v_actor is null then raise exception 'Sign in is required.'; end if;
  select * into v_order from public.orders where id = p_order_id for update;
  if not found then raise exception 'Order not found.'; end if;

  if public.has_role('admin') then
    v_allowed := true;
  elsif v_order.buyer_id = v_actor then
    v_allowed := (p_new_status = 'cancelled' and v_order.status in ('pending_payment','confirmed'))
      or (p_new_status = 'delivered' and v_order.status = 'shipped');
  elsif public.is_store_owner(v_order.store_id) then
    v_allowed := (v_order.status = 'confirmed' and p_new_status = 'accepted')
      or (v_order.status = 'accepted' and p_new_status = 'processing')
      or (v_order.status = 'processing' and p_new_status = 'ready_for_delivery')
      or (v_order.status = 'ready_for_delivery' and p_new_status = 'shipped');
  end if;

  if not v_allowed then raise exception 'You are not allowed to make this order status change.'; end if;

  update public.orders set status = p_new_status where id = p_order_id;
  v_message := 'Order status updated to ' || replace(p_new_status::text, '_', ' ') || '.';
  insert into public.notifications(user_id, title, body)
    values (v_order.buyer_id, 'MAVO order update', v_message);
  insert into public.notifications(user_id, title, body)
    select s.owner_id, 'MAVO order update', v_message
    from public.stores s where s.id = v_order.store_id and s.owner_id <> v_actor;
  return p_new_status;
end;
$$;

revoke all on function public.transition_order_status(uuid,public.order_status) from public, anon;
grant execute on function public.transition_order_status(uuid,public.order_status) to authenticated;

-- Supabase Storage buckets. Product media: public read, owner upload/update/delete
-- only within a folder named with their authenticated user UUID.
insert into storage.buckets(id, name, public, file_size_limit, allowed_mime_types)
values
  ('mavo-products','mavo-products',true,104857600,
   array['image/jpeg','image/png','image/webp','video/mp4','video/webm']),
  ('mavo-chat','mavo-chat',false,20971520,
   array['image/jpeg','image/png','image/webp','application/pdf'])
on conflict (id) do nothing;

create policy "public read MAVO product media"
  on storage.objects for select using (bucket_id = 'mavo-products');

create policy "users upload own MAVO product media"
  on storage.objects for insert to authenticated
  with check (bucket_id = 'mavo-products' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "users update own MAVO product media"
  on storage.objects for update to authenticated
  using (bucket_id = 'mavo-products' and (storage.foldername(name))[1] = auth.uid()::text)
  with check (bucket_id = 'mavo-products' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "users delete own MAVO product media"
  on storage.objects for delete to authenticated
  using (bucket_id = 'mavo-products' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "conversation participants read MAVO chat files"
  on storage.objects for select to authenticated
  using (
    bucket_id = 'mavo-chat'
    and exists (
      select 1 from public.conversations c
      where c.id::text = (storage.foldername(name))[1]
        and (c.buyer_id = auth.uid() or c.seller_id = auth.uid() or public.has_role('admin'))
    )
  );

create policy "conversation participants upload MAVO chat files"
  on storage.objects for insert to authenticated
  with check (
    bucket_id = 'mavo-chat'
    and exists (
      select 1 from public.conversations c
      where c.id::text = (storage.foldername(name))[1]
        and (c.buyer_id = auth.uid() or c.seller_id = auth.uid())
    )
  );
