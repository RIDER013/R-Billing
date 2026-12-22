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

## Local validation
Run `npm install`, `npm run check`, and `npm test` from this directory. The Node test suite checks the public health endpoint, CORS preflight, authentication rejection for order creation, fail-closed webhook configuration, required Razorpay event IDs, invalid webhook signatures, and duplicate-event idempotency. Webhook event IDs are checked before processing and recorded only after successful processing, so a failed D1 operation can be retried; repeated IDs are acknowledged without reprocessing. GitHub Actions runs these checks on every push.

## API
- `GET /health` — public health check.
- `POST /razorpay/orders` — Firebase ID token required; JSON: `{"amountPaise":10000,"invoiceId":"123"}`. Both fields are required; the invoice ID is stored with the Firebase user in D1.
- `POST /razorpay/verify` — Firebase ID token required; Razorpay checkout response fields required. The Worker checks order ownership, signature, captured status, amount, and currency against D1 before reporting success.
- `POST /razorpay/webhook` — Razorpay signature required; public callback verified with webhook secret.
- `POST /gst/einvoice` and `POST /gst/ewaybill` — explicit placeholder responses (501); no fake GST submission.

## Important
Firebase ID tokens are verified against project `r-billing`. D1 is required to bind an order to its Firebase user before payment verification. Test keys must be used until the integration has been reviewed. Configure restrictive Firebase/Firestore Security Rules before storing customer or invoice data. The Android app now starts Razorpay Standard Checkout through a server-created order. The invoice is updated only after the Worker verifies the signature and confirms a captured payment with matching amount and currency. The app also includes conflict-aware two-way cloud snapshot sync. It is scheduled on app launch, requested again when the app resumes, and periodically by WorkManager (minimum interval 15 minutes; Android may defer background work). It never silently overwrites concurrent edits.

## Android cloud sync setup
- Enable Firebase Authentication → Email/Password in the Firebase Console.
- Publish the repository's root `firestore.rules` with `firebase deploy --only firestore:rules`.
- Android schedules sync at app startup, requests sync again on app resume for signed-in users, and runs periodic WorkManager sync (minimum interval 15 minutes, subject to Android scheduling and network constraints).
- Sync uses the full validated backup snapshot. If both local and cloud copies changed since the last common snapshot, background sync preserves both and flags a conflict for the user to resolve in the Cloud screen. Uploads use a Firestore transaction to reject stale writes if another device changes the cloud copy during upload.
- Cloud snapshots larger than the safe Firestore document payload limit are rejected; users can still export a local JSON backup.


## GST provider integration status
The GST endpoints deliberately return HTTP 501 until an authorised GSP/ASP provider is selected and its current API specification is available. Provider-specific authentication, request signing, payload mapping, response parsing, invoice/e-way-bill status handling, and sandbox/production URLs must be implemented against that provider's documented contract. Do not add provider credentials to the Android app or repository; store them as Cloudflare Worker secrets after provider onboarding. No live GST submission is claimed before that integration is implemented and verified.
