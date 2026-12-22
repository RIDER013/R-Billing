# R-Billing by RIDER

R-Billing is an offline-first native Android billing and small-business operations app.

## Core features

- Customer records with contact, address and tax details, search and customer-wise invoice history.
- Create, edit, duplicate and delete GST/tax invoices with multiple line items, discounts, due dates and notes.
- Full and partial payment tracking, payment history, balances and overdue status.
- Invoice PDF generation, invoice sharing and payment-reminder sharing.
- Product inventory with SKU, barcode, unit, stock quantity and low-stock thresholds.
- Barcode scanning from the invoice editor to add matching inventory products.
- Purchase invoices, supplier records and stock updates.
- Expense records, multi-item quotations and delivery challans.
- Business reports with date filters, sales, purchases, expenses, outstanding amounts and tax totals.
- Offline RIDER Smart Assistant with rule-based outstanding, overdue-payment and low-stock insights. It is not a generative AI model.
- Local JSON backup export and restore for business records.

## Technology

- Native Kotlin, Jetpack Compose and Material 3.
- Room / SQLite local database.
- Firebase Authentication (Email/Password) and Cloud Firestore for account-based cloud backup/sync.
- Cloudflare Worker API with Cloudflare D1 for server-side Razorpay order/payment verification.
- Razorpay Checkout SDK for online invoice payments when the merchant's Razorpay credentials are configured.
- Minimum Android 7.0 (API 24); compile/target SDK 36; Java 17; Gradle 8.9.
- Application ID: `com.rider.invoxa`.

## Cloud and payment configuration

### Firebase

- Firebase project: `r-billing`.
- Email/Password Authentication must be enabled in Firebase Console.
- Cloud snapshots are stored under `users/{uid}/backups/latest` in Firestore. Firestore rules restrict access to the signed-in owner.
- WorkManager schedules periodic sync (subject to Android background-work and network constraints), and the app also requests sync on launch/resume.
- If local and remote snapshots have both changed, the app marks a conflict rather than silently overwriting either copy.
- Users can continue core billing locally without signing in.

### Cloudflare Worker and D1

- Worker: `r-billing`.
- API base URL: https://r-billing.ridergeming170.workers.dev
- Health endpoint: https://r-billing.ridergeming170.workers.dev/health
- D1 binding: `DB`, database: `r-billing`.
- Razorpay order creation and verification require Firebase ID-token authentication, D1 and server-side Razorpay credentials.
- Never put Razorpay secrets in the Android app, source control, README, logs or support messages.

### Razorpay

- The app uses server-created orders and server-side signature/payment verification before recording an online payment.
- Configure `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` and `RAZORPAY_WEBHOOK_SECRET` as Cloudflare Worker secrets before enabling live payment collection.
- The webhook endpoint is `/razorpay/webhook`; configure the required Razorpay events in the Razorpay dashboard.
- **Current setup note:** Razorpay API keys and webhook secret have not yet been configured. Online payments therefore are not operational in this deployment. Use Test Mode for validation before any production activation.
- Payment processing is provided by Razorpay. R-Billing does not store card numbers, CVV or UPI PINs.

### GST services

- Live GST e-invoice and e-way bill submission is not configured.
- `/gst/einvoice` and `/gst/ewaybill` currently return HTTP 501 placeholders until an authorised GSP/ASP provider, API contract and credentials are configured.
- Reports and tax calculations in the app are records/tools only; they are not GST returns, tax advice or proof of portal filing.

## Data and privacy

- Core customer, invoice, inventory, purchase, expense and business-profile data is stored locally on the device.
- If a user signs in and enables cloud features, a JSON snapshot of business data is synced to that user's Firestore backup document.
- Camera permission is requested for barcode scanning when the user starts that feature. The app does not need camera access for ordinary billing.
- JSON backup files and shared invoices may contain customer and business information. Users should store and share them carefully.
- See [PRIVACY_POLICY.md](PRIVACY_POLICY.md). Replace its contact placeholders and publish an accessible privacy-policy URL before Play Store submission.

## Build and verification

Run from the repository root with JDK 17, Android SDK 36 and Gradle 8.9:

- Debug APK: `gradle :app:assembleDebug`
- Release APK: `gradle :app:assembleRelease`
- Release Android App Bundle: `gradle :app:bundleRelease`
- Instrumented tests on a running Android 16 / API 36 emulator: `gradle :app:connectedDebugAndroidTest`
- Worker checks: `cd worker && npm install --no-package-lock --ignore-scripts && npm run check && npm test`

Release minification and resource shrinking are enabled with the app's ProGuard/R8 rules. A release bundle is signed only when the Android upload-keystore environment variables are provided:

- `ANDROID_KEYSTORE_PATH`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

For CI, configure the corresponding repository secrets (the keystore file is supplied as `ANDROID_KEYSTORE_BASE64`). Without signing secrets, CI can still build an unsigned AAB for build validation; an unsigned AAB cannot be uploaded to Google Play.

## Release checklist

- Verify the live `/health` endpoint from a network with DNS/internet access.
- Configure and test Razorpay credentials in Test Mode before enabling online payments.
- Complete an end-to-end signed AAB build and test the release build on supported devices.
- Replace the privacy-policy contact placeholders and publish the policy at a publicly accessible HTTPS URL.
- Complete Play Console app-content, data-safety, target API and store-listing declarations accurately.
- Configure an authorised GST provider only if live e-invoice/e-way bill functionality is required.
