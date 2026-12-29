-- MAVO seller verification payment reference workflow.
-- Users can submit a bKash/Nagad transaction reference, but cannot mark a payment paid.
-- An administrator must verify the transaction in the merchant account before approval.

create or replace function public.submit_seller_verification_reference(
  p_application_id uuid,
  p_provider text,
  p_transaction_id text
)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  v_user uuid := auth.uid();
  v_application public.seller_applications%rowtype;
  v_payment_id uuid;
  v_reference text := upper(trim(coalesce(p_transaction_id, '')));
begin
  if v_user is null then
    raise exception 'Sign in is required.';
  end if;

  if p_provider not in ('bkash', 'nagad') then
    raise exception 'Choose bKash or Nagad.';
  end if;

  if char_length(v_reference) < 6 or char_length(v_reference) > 80 then
    raise exception 'Enter a valid transaction reference.';
  end if;

  select * into v_application
    from public.seller_applications
   where id = p_application_id and user_id = v_user
   for update;

  if not found then
    raise exception 'Seller application not found.';
  end if;

  if v_application.status <> 'pending_payment' then
    raise exception 'This application is not waiting for payment.';
  end if;

  if exists (
    select 1 from public.payments
     where provider_transaction_id = v_reference
  ) then
    raise exception 'This transaction reference has already been submitted.';
  end if;

  insert into public.payments (
    user_id, provider, purpose, amount_bdt, status, provider_transaction_id
  ) values (
    v_user, p_provider, 'seller_verification', 99, 'pending', v_reference
  )
  returning id into v_payment_id;

  update public.seller_applications
     set payment_reference = v_reference,
         status = 'under_review'
   where id = p_application_id;

  insert into public.notifications(user_id, title, body)
  values (
    v_user,
    'Seller verification payment submitted',
    'Your ৳99 payment reference was submitted and is waiting for manual verification.'
  );

  return v_payment_id;
end;
$$;

revoke all on function public.submit_seller_verification_reference(uuid, text, text) from public, anon;
grant execute on function public.submit_seller_verification_reference(uuid, text, text) to authenticated;
