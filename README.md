# R-Billing

**RIDER · Native Android Billing & Business Operations**

R-Billing is an offline-first Android application for small-business billing and day-to-day operations. The production app is built with **Kotlin, Jetpack Compose, Material 3 and Room/SQLite**. Local billing workflows work on-device; Firebase cloud backup/sign-in and Razorpay online payments are optional integrations that require the buyer's own service configuration.

> **Marketplace source package:** This repository is the Android source project. Before building, configure your own Firebase Android app (required by the current app startup/auth implementation). Online Razorpay payments additionally require a separately deployed Cloudflare Worker and Razorpay test/live credentials. No production signing key is included.

## Features

- **Dashboard:** sales, collected payments, outstanding balances and business shortcuts.
- **Customers:** customer directory, contact/tax details and invoice history.
- **Invoices:** multi-item invoices, tax/discount, due dates, partial/full payments, status tracking, PDF export/share and reminders.
- **Inventory:** SKU/barcode, stock levels, low-stock alerts and invoice-linked stock movements.
- **Suppliers & purchases:** supplier records, purchase invoices, item lines, tax, payments and inventory updates.
- **Expenses:** categorized expense records and reporting.
- **Quotations:** multi-item quotations and conversion into invoices.
- **Delivery challans:** itemized challans and conversion into invoice drafts.
- **Reports:** date-filtered sales, payment, due, purchase and expense summaries. These are operational summaries, not official tax filings.
- **RIDER Smart Assistant:** offline, rule-based follow-up and low-stock insights; it is not generative AI and does not call an AI API.
- **Backup & restore:** validated JSON export/import through Android's document picker.
- **Optional cloud sync:** Firebase Authentication + Firestore, with conflict-aware snapshot synchronization.
- **Optional online payment:** Razorpay Checkout through an independently configured Cloudflare Worker. GST e-invoice/e-way bill endpoints are placeholders (HTTP 501), not live integrations.

## Technology

| Area | Implementation |
|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 |
| Local persistence | Room / SQLite |
| Background work | WorkManager |
| Barcode | ZXing Android Embedded |
| Sign-in/cloud | Firebase Authentication, Google Sign-In, Cloud Firestore |
| Online payments | Razorpay Checkout + Cloudflare Worker + D1 |
| Android | minSdk 24 (Android 7.0), compile/target SDK 36 |
| Toolchain | JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21 |

## Quick start

1. Install Android Studio with Android SDK Platform 36, Build Tools 36.0.0 and JDK 17.
2. Clone/download this repository.
3. Create a Firebase project and register an Android app with application ID `com.rider.invoxa`.
4. Enable **Authentication → Google**. Add the SHA-1 fingerprints for your debug and release signing certificates to the Firebase Android app.
5. Download your own Firebase `google-services.json` and place it at `app/google-services.json`. The real file is intentionally git-ignored; never commit your private project configuration.
6. Open the project in Android Studio and sync Gradle.
7. Build/run the app on an Android 7.0+ device or emulator.

Command-line debug build:

```bash
gradle :app:assembleDebug
```

Full installation, Firebase, signing, backend and customization steps are in **[DOCUMENTATION.md](DOCUMENTATION.md)**.

## Signed release build

The GitHub Actions workflow **Android APK and AAB build** can be started from **Actions → Android APK and AAB build → Run workflow**. It builds a debug APK and, when all four signing secrets are configured, a signed release APK and AAB. The workflow fails if signing secrets are missing; it does not label unsigned files as upload-ready.

Configure these repository Actions secrets:
- `ANDROID_KEYSTORE_BASE64` — base64-encoded bytes of your private upload keystore
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Use a signing key controlled by the publisher who will maintain future updates. Keep secure backups and never commit/share the keystore or passwords. After a successful run, download the `R-Billing-release-signed` artifact ZIP from that exact run. Verify the APK with `apksigner verify --verbose --print-certs app-release.apk` and the AAB with `jarsigner -verify -verbose -certs app-release.aab`.

See [DOCUMENTATION.md](DOCUMENTATION.md#6-release-keystore-and-github-actions-signing).

## Optional payment backend

The app's payment API URL is configured with the Gradle property `R_BILLING_API_BASE_URL`. Configure it to your own HTTPS Cloudflare Worker URL in your local `~/.gradle/gradle.properties` (not in this public repository). Deploy the Worker in `worker/`, create its D1 database, set `FIREBASE_PROJECT_ID`, and add Razorpay credentials as Cloudflare **Secrets**. Follow the full guide before enabling online payments.

Do not put Razorpay secrets, keystore passwords, Firebase service-account private keys or other server credentials in Android source, this repository, or the APK.

## Repository map

- `app/` — native Android application and resources
- `worker/` — optional Cloudflare Worker payment API and D1 schema
- `firestore.rules` — owner-scoped Firestore backup rules
- `.github/workflows/` — CI/build workflows
- `DOCUMENTATION.md` — buyer installation, configuration, build and customization guide
- `PRIVACY_POLICY.md` — current developer contact and data-handling policy

## Important limitations and buyer responsibilities

- Firebase configuration is buyer-owned. Add your own `app/google-services.json`; this file is ignored by Git.
- The optional Worker must be deployed and configured by the buyer. The repository does not include Razorpay credentials or a signing keystore.
- GST e-invoice/e-way bill live submission is not implemented. Do not advertise it as an active feature.
- The assistant is local rule-based logic, not a generative AI model.
- The current `PRIVACY_POLICY.md` identifies the original developer and support contacts. A buyer who redistributes or operates a modified product must replace the operator identity, contact details, enabled-provider descriptions and policy URL with accurate information.
- Review third-party SDK licences and marketplace-specific source-code packaging requirements before listing.

## Licence

No open-source redistribution licence is granted by this repository unless a separate licence file is supplied. Third-party libraries and bundled fonts remain subject to their respective licences. For commercial resale, the seller must ensure they own or have rights to every distributed asset and dependency.
