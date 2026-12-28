-- Prevent duplicate open seller applications for the same account.
-- A rejected application may be resubmitted; approved sellers already have a store.
create unique index if not exists seller_applications_one_open_per_user_idx
  on public.seller_applications(user_id)
  where status in ('pending_payment', 'under_review');

create index if not exists seller_applications_admin_queue_idx
  on public.seller_applications(status, created_at desc);
