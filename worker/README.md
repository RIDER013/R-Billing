# R-Billing Cloudflare Worker

Worker URL: https://r-billing.ridergeming170.workers.dev

## Required setup
1. Create a Cloudflare D1 database named `r-billing`.
2. Replace `database_id` in `wrangler.toml` with the actual D1 database ID.
3. For a new D1 database, run `npm install`, then `npm run db:migrate`, then `npm run deploy`. If an existing database has the older `payment_orders` table without `invoice_id`, run `npm run db:migrate:legacy-invoice-id` exactly once before deployment. Do not run that legacy migration if the column already exists.
4. In Cloudflare Dashboard → Workers & Pages → r-billing → Settings → Variables and Secrets, add these as **Secrets** (not plaintext vars):
   - `RAZORPAY_KEY_ID` (Razorpay Test Mode key ID)
   - `RAZORPAY_KEY_SECRET` (Razorpay Test Mode secret)
   - `RAZORPAY_WEBHOOK_SECRET` (a separate webhook secret you choose in Razorpay webhook configuration)
5. Set the Razorpay webhook URL to `https://r-billing.ridergeming170.workers.dev/razorpay/webhook` and subscribe to `payment.captured`, `payment.failed`, and `order.paid`.
6. Keep all Razorpay secrets in Worker secrets only. Never put them in Android source, Gradle config, Firebase, or GitHub.

## API
- `GET /health` — public health check.
- `POST /razorpay/orders` — Firebase ID token required; JSON: `{"amountPaise":10000,"invoiceId":"optional"}`.
- `POST /razorpay/verify` — Firebase ID token required; Razorpay checkout response fields required. The Worker checks order ownership, signature, captured status, amount, and currency against D1 before reporting success.
- `POST /razorpay/webhook` — Razorpay signature required; public callback verified with webhook secret.
- `POST /gst/einvoice` and `POST /gst/ewaybill` — explicit placeholder responses (501); no fake GST submission.

## Important
Firebase ID tokens are verified against project `r-billing`. D1 is required to bind an order to its Firebase user before payment verification. Test keys must be used until the integration has been reviewed. Configure restrictive Firebase/Firestore Security Rules before storing customer or invoice data. The Android app now starts Razorpay Standard Checkout through a server-created order. The invoice is updated only after the Worker verifies the signature and confirms a captured payment with matching amount and currency. The app also includes conflict-aware two-way cloud snapshot sync (user-triggered; it does not silently overwrite concurrent edits).

## Android cloud sync setup
- Enable Firebase Authentication → Email/Password in the Firebase Console.
- Publish the repository's root `firestore.rules` with `firebase deploy --only firestore:rules`.
- Android schedules an initial background sync after sign-in, on app resume, and periodically while network is available (WorkManager minimum interval: 15 minutes).
- Sync uses the full validated backup snapshot. If both local and cloud copies changed since the last common snapshot, background sync preserves both and flags a conflict for the user to resolve in the Cloud screen. Cloud uploads should use a transaction to reject stale writes if another device changes the cloud copy during upload.
- Cloud snapshots larger than the safe Firestore document payload limit are rejected; users can still export a local JSON backup.
