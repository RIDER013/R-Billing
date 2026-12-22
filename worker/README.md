# R-Billing Cloudflare Worker

Worker URL: https://r-billing.ridergeming170.workers.dev

## Required setup
1. Create a Cloudflare D1 database named `r-billing`.
2. Replace `database_id` in `wrangler.toml` with the actual D1 database ID.
3. Run `npm install`, then `npm run db:migrate`, then `npm run deploy`.
4. In Cloudflare Dashboard → Workers & Pages → r-billing → Settings → Variables and Secrets, add these as **Secrets** (not plaintext vars):
   - `RAZORPAY_KEY_ID` (Razorpay Test Mode key ID)
   - `RAZORPAY_KEY_SECRET` (Razorpay Test Mode secret)
   - `RAZORPAY_WEBHOOK_SECRET` (a separate webhook secret you choose in Razorpay webhook configuration)
5. Set the Razorpay webhook URL to `https://r-billing.ridergeming170.workers.dev/razorpay/webhook` and subscribe to `payment.captured`, `payment.failed`, and `order.paid`.
6. Keep all Razorpay secrets in Worker secrets only. Never put them in Android source, Gradle config, Firebase, or GitHub.

## API
- `GET /health` — public health check.
- `POST /razorpay/orders` — Firebase ID token required; JSON: `{"amountPaise":10000,"invoiceId":"optional"}`.
- `POST /razorpay/verify` — Firebase ID token required; Razorpay checkout response fields required.
- `POST /razorpay/webhook` — Razorpay signature required; public callback verified with webhook secret.
- `POST /gst/einvoice` and `POST /gst/ewaybill` — explicit placeholder responses (501); no fake GST submission.

## Important
Firebase ID tokens are verified against project `r-billing`. D1 is required to bind an order to its Firebase user before payment verification. Test keys must be used until the integration has been reviewed. Configure restrictive Firebase/Firestore Security Rules before storing customer or invoice data. The Worker is a backend API foundation; it does not by itself add an Android checkout screen or implement full Room↔Firestore data synchronisation.
