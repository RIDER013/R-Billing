# R-Billing Cloudflare Worker (optional payment backend)

This Worker is an optional companion service for Razorpay order creation and server-side payment verification. It is not required for local billing, invoices, inventory, reports or manual JSON backup.

## Buyer-owned resources

Create your own Cloudflare account, D1 database, Firebase project and Razorpay account. Do not reuse the seller's Worker, D1 database, Firebase project or payment credentials.

1. Install Node.js 22.
2. Run `npm install` in this directory.
3. Run `npx wrangler login`.
4. Create a D1 database: `npx wrangler d1 create r-billing`.
5. Copy the returned database ID into `wrangler.toml`, replacing `REPLACE_WITH_YOUR_D1_DATABASE_ID`.
6. Set `FIREBASE_PROJECT_ID` in `wrangler.toml` to your Firebase project ID.
7. Apply schema and deploy:

```bash
npm run db:migrate
npm run deploy
```

8. In Cloudflare Worker Settings → Variables and Secrets, add these as **Secrets**:
   - `RAZORPAY_KEY_ID` (test key ID initially)
   - `RAZORPAY_KEY_SECRET` (test key secret)
   - `RAZORPAY_WEBHOOK_SECRET` (separate webhook signing secret)
9. Set Razorpay webhook URL to `https://YOUR-WORKER-DOMAIN/razorpay/webhook`; subscribe to `payment.captured`, `payment.failed` and `order.paid`.
10. Set Android Gradle property `R_BILLING_API_BASE_URL=https://YOUR-WORKER-DOMAIN` in your user-level Gradle properties and rebuild.

## API

- `GET /health` — health check.
- `POST /razorpay/orders` — Firebase ID token required; creates an order bound to the authenticated user/invoice.
- `POST /razorpay/verify` — Firebase ID token required; validates ownership, signature, captured status, amount and currency.
- `POST /razorpay/webhook` — validates Razorpay webhook signature and event ID.
- `POST /gst/einvoice` and `POST /gst/ewaybill` — explicit HTTP 501 placeholders; no live GST provider integration.

## Local validation

```bash
npm install
npm run check
npm test
```

Tests cover health, CORS preflight, authentication rejection, missing secret behavior, webhook event validation, signature rejection and idempotency. Passing local tests does not replace end-to-end Razorpay test-mode verification.

## Security

Never commit Razorpay keys, webhook secrets, Firebase Admin private keys or other server credentials. Keep them in Cloudflare Worker Secrets. Keep Firestore rules owner-scoped. Configure rate limiting, monitoring, production CORS restrictions and provider compliance before production. Use Razorpay Test Mode until the complete flow is verified.

## GST integration

GST endpoints deliberately return HTTP 501 until an authorised GSP/ASP provider is selected and its documented contract is implemented. Do not advertise live GST e-invoice/e-way bill submission.
