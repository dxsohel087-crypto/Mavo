# MAVO — Bangladesh Multi-Vendor Marketplace

> **MAVO — Made for Bangladesh.**

MAVO is being built as one marketplace across a responsive website and a native Android app, backed by one shared Supabase/PostgreSQL platform.

## Platforms and stack

- **Website:** React, TypeScript, Vite.
- **Android:** Kotlin, Jetpack Compose, Android Gradle Plugin.
- **Shared backend:** Supabase Auth (Google OAuth), PostgreSQL, Row Level Security, Storage, Realtime, and Edge Functions.
- **Market:** Bangladesh only at launch; BDT (৳), Bangla + English, Asia/Dhaka.
- **Android application ID:** `com.mavo.marketplace`.

Both clients must use the same user identities, stores, products, orders, payments, conversations, and notifications. Do not implement a separate Android-only data store.

## Marketplace requirements

- Buyer, Seller, and Admin roles; admin access is granted privately, never through public signup.
- Google sign-in only; collect first/last name and buyer/seller intent on first sign-in.
- Seller application with a one-time ৳99 verification fee and manual admin review.
- Product posts are either 1–5 photos OR one video up to 30 seconds.
- Seller cost price is private; buyers only see selling prices.
- Stores, product discovery, search, saved stores, wishlist, multi-store cart, Bangladesh address checkout, order tracking, inbox, reviews, complaints, and notifications.
- Payment adapters for authorized SSLCommerz, bKash, and Nagad integrations; COD only where eligible. Begin with sandbox credentials.
- Seller-configured rule-based auto replies (not AI).
- Admin moderation, audit logs, coupons, flash sales, banners, and analytics.

## Repository layout

- `src/` — responsive React website.
- `app/` — native Kotlin Android application.
- `supabase/migrations/` — shared PostgreSQL schema and Row Level Security.
- `.github/workflows/` — automated web and Android build checks.

## Build locally or in cloud CI

Website:
```sh
npm install
npm run build
```

Android (requires Android SDK):
```sh
gradle :app:assembleDebug
```

GitHub Actions is configured to build both clients on pushes and pull requests.

## Backend setup

1. Create a Supabase project.
2. Add GitHub repository Actions secrets `VITE_SUPABASE_URL` and `VITE_SUPABASE_ANON_KEY` (the public anon/publishable key only; never add the service-role key to the website or Android app).
3. Apply SQL migrations in `supabase/migrations/` in numerical order using the Supabase SQL editor or Supabase CLI. Migration 0004 adds the expanded seller-review fields.
4. Configure Google OAuth redirect URLs in Supabase and Google Cloud.
5. Configure Storage buckets and policies for product media and chat attachments (migration 0002 creates the buckets/policies).
6. Deploy Edge Functions with the Supabase CLI. The initial `create-checkout` function creates validated orders; online payment initiation and provider verification still require merchant credentials and webhook functions.
7. Add provider secrets only to Supabase Edge Function secrets; never commit them to this repository.

## Security and launch gates

- RLS is enabled in the initial schema. Review every policy before production.
- Client input must never be trusted for roles, product price, stock, payment status, seller approval, or order status.
- Payment status must be confirmed server-to-server using provider callbacks/API verification.
- Seller cost prices are stored separately from public product data.
- Migration 0002 adds persistent carts, atomic multi-seller checkout, a ৳99 seller-approval gate, media buckets/policies, and seller auto-replies. It is still not a complete production backend: provider payment webhooks, Android auth/backend integration, seller/admin UI, rate limits, and end-to-end/security tests remain required.
- Never claim production readiness until security review and end-to-end tests pass.

## Current delivery status

- [x] React + TypeScript website foundation.
- [x] Native Android Kotlin/Compose application foundation.
- [x] Shared PostgreSQL schema and baseline Row Level Security policies.
- [x] SQL function quoting and trigger return syntax repaired in migrations 0001 and 0002 (migrations still need to be applied and tested in a real Supabase project).
- [x] Persistent cart schema, atomic multi-seller checkout RPC, server-side price/stock validation, and COD order creation foundation.
- [x] Product-media and private chat Storage bucket/policy foundation; photo/video constraints (video up to 30 seconds).
- [x] Website Google OAuth sign-in flow (requires Supabase and Google OAuth configuration).
- [x] Website seller application form writes the signed-in user's business name, phone, and district to Supabase.
- [x] Prevent duplicate pending seller applications with migration 0003.
- [x] Expanded seller applications with owner, business type, product details, full address, licence status, online presence, delivery capacity, return handling and seller-policy agreement (migration 0004).
- [x] Android seller application draft with Bangladesh mobile-number validation and review preview (local only; requires sign-in/backend before submission).
- [x] Android cart quantity increase/decrease and remove controls (local demo state).
- [x] Android INTERNET permission for upcoming backend calls.
- [ ] Android Google OAuth and shared Supabase integration.
- [ ] Seller ৳99 payment initiation, provider webhooks, and trusted payment verification.
- [ ] Seller product publishing and media-upload UI on website and Android.
- [ ] Buyer address book, persistent cart UI, checkout UI, and order history/tracking UI.
- [ ] bKash, Nagad, and SSLCommerz merchant integrations.
- [ ] Realtime inbox, notifications UI, reviews, and admin console.
- [ ] Full automated tests, security review, and Play Store release preparation.

Do not mark external integrations complete until real credentials are configured and end-to-end tests pass.


### Bangladesh seller location dropdown data

The seller application uses an offline bilingual dataset for all 64 districts and 495 upazilas. The upazila list is filtered by the selected district in both the website and Android app. Dataset source: [Open Admin Data — Bangladesh Administrative Divisions](https://github.com/open-admin-data/bangladesh-administrative-divisions), licensed under CC BY 4.0.
