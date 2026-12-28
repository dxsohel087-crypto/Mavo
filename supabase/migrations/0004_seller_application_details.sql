-- Expand seller applications so admins can make informed review decisions.
-- Keep identity documents and payout credentials out of this table; collect them only
-- through a dedicated private verification flow after the user is authenticated.
alter table public.seller_applications
  add column if not exists owner_full_name text,
  add column if not exists business_type text,
  add column if not exists product_categories text,
  add column if not exists business_description text,
  add column if not exists business_address text,
  add column if not exists upazila text,
  add column if not exists trade_license_status text,
  add column if not exists online_presence_url text,
  add column if not exists fulfillment_method text,
  add column if not exists return_policy text,
  add column if not exists expected_monthly_orders text,
  add column if not exists seller_agreement_accepted boolean not null default false;

alter table public.seller_applications
  add constraint seller_applications_business_type_check
    check (business_type is null or business_type in ('individual','registered','online','local')),
  add constraint seller_applications_trade_license_status_check
    check (trade_license_status is null or trade_license_status in ('yes','no','applied','not_required')),
  add constraint seller_applications_fulfillment_method_check
    check (fulfillment_method is null or fulfillment_method in ('self','courier','both')),
  add constraint seller_applications_expected_monthly_orders_check
    check (expected_monthly_orders is null or expected_monthly_orders in ('1-10','11-50','51-100','100+'));
