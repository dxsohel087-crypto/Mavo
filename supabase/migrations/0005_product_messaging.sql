-- Allow a signed-in buyer to start or resume a conversation with the owner
-- of an active product. Clients cannot choose or impersonate the seller.
create or replace function public.start_product_conversation(p_product_id uuid)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  v_buyer uuid := auth.uid();
  v_seller uuid;
  v_conversation uuid;
begin
  if v_buyer is null then
    raise exception 'Sign in is required.';
  end if;

  select s.owner_id
    into v_seller
    from public.products p
    join public.stores s on s.id = p.store_id
   where p.id = p_product_id
     and p.status = 'active'
     and s.is_active = true;

  if v_seller is null then
    raise exception 'This product is not available for messaging.';
  end if;
  if v_seller = v_buyer then
    raise exception 'You cannot message your own store.';
  end if;

  insert into public.conversations(buyer_id, seller_id, product_id)
  values (v_buyer, v_seller, p_product_id)
  on conflict (buyer_id, seller_id, product_id)
  do update set product_id = excluded.product_id
  returning id into v_conversation;

  return v_conversation;
end;
$$;

revoke all on function public.start_product_conversation(uuid) from public, anon;
grant execute on function public.start_product_conversation(uuid) to authenticated;
