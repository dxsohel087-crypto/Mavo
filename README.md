# MAVO — Bangladesh Multi-Vendor Marketplace

> Working project name: **MAVO** (brand name is provisional and can be replaced before public launch).
> Tagline draft: **Made for Bangladesh.**

A Bangladesh-first multi-vendor marketplace where independent sellers can create stores and sell products to buyers.

## Product goals

- Bangla and English user experience.
- BDT (৳), Bangladesh addresses, and Asia/Dhaka timezone.
- Buyer, seller, and administrator roles with server-enforced permissions.
- Product discovery, seller stores, cart, checkout, orders, messaging, notifications, and moderation.
- Mobile-first responsive web application, prepared for a later Android/Play Store release.

## Proposed technology

- React + TypeScript + Vite
- Tailwind CSS
- Supabase: PostgreSQL, Google OAuth, Storage, Realtime, and Edge Functions
- Server-side payment integrations; never expose secret keys in browser code

Final provider configuration and credentials must be supplied by the project owner. Do not commit secrets, service-role keys, OAuth client secrets, or payment credentials.

## Delivery plan

### Phase 0 — Foundation
- Confirm final brand name, logo, and visual reference.
- Establish app structure, design tokens, routing, environment configuration, and responsive shell.
- Configure Supabase project, Google OAuth redirect URLs, database migrations, and Row Level Security.

### Phase 1 — Marketplace MVP
- Google sign-in and profile setup.
- Buyer/seller role selection.
- Seller application, ৳99 one-time verification workflow, and admin approval.
- Public stores and product listing (photo post: 1–5 images OR video post: one video up to 30 seconds).
- Home, Explore, search, product details, Save Store, and wishlist.

### Phase 2 — Commerce
- Cart and Bangladesh checkout/address flow.
- Server-validated order creation and inventory handling.
- Payment adapter in sandbox mode (SSLCommerz first; other authorized providers later).
- Order status transitions and buyer/seller order dashboards.

### Phase 3 — Communication and trust
- Buyer–seller inbox, product-linked conversations, validated attachments.
- Seller-configured rule-based auto-replies (not AI).
- Verified-purchase reviews, notifications, complaints, and moderation.

### Phase 4 — Operations and launch
- Admin control center, audit logs, analytics, coupons, flash sales, and banners.
- Security review, accessibility, performance, backups, and end-to-end QA.
- Android packaging, privacy policy, Play Store assets, and release checklist.

## Important launch and safety rules

- A UI screen is not considered complete until its workflow is connected to persisted data and tested.
- Never trust client-supplied role, price, stock, payment status, seller approval, or order status.
- Payment success must come from verified server callbacks/API verification, not a button click or browser redirect.
- Keep seller cost price private from buyers.
- Use database constraints, Row Level Security, server-side validation, rate limits, and audit logs.
- Start with payment sandbox credentials; production payments require merchant onboarding and provider approval.
- Do not claim production readiness until security and end-to-end tests pass.

## Repository status

Initial planning document. Application code, backend configuration, migrations, and tests are not yet present.
