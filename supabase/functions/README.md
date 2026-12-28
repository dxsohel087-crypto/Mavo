# MAVO Supabase Edge Functions

Deploy with the Supabase CLI after applying every migration:

```sh
supabase functions deploy create-checkout
```

The Supabase project URL and anon key are injected by Supabase. Set `MAVO_ALLOWED_ORIGIN` to the deployed MAVO website origin before production use.

## create-checkout

Requires a signed-in user's Supabase access token. Accepts:

```json
{
  "address_id": "UUID",
  "payment_method": "cod",
  "items": [{ "product_id": "UUID", "quantity": 2 }]
}
```

The database RPC validates ownership, product availability, current prices and stock, and creates one order per seller atomically. Delivery fee is currently a provisional rule (৳60 per seller order; free over ৳2,000) and must be confirmed before launch.

Online checkout deliberately stops before payment initiation until verified sandbox merchant credentials and provider callback URLs are configured. Never mark an online order paid from the client.
