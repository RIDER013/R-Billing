# R-Billing — Buyer Installation & Technical Documentation 

**Product:** R-Billing  
**Brand:** RIDER  
**Project reference:** RIDER-RB-20261221-001  
**Android application ID / namespace:** `com.rider.invoxa`  
**Minimum Android:** 7.0 / API 24  
**Compile / target SDK:** 36  
**Java:** 17 · **Gradle:** 8.9 · **AGP:** 8.7.3 · **Kotlin:** 2.0.21

This document is written for a source-code buyer. Replace all sample/project-specific configuration with services and credentials owned by you. Do not reuse the original seller's Firebase project, Cloudflare database, payment account, OAuth client or signing key.

## 1. Product overview

R-Billing is a native Android billing and small-business operations app. Core business records are stored locally in Room/SQLite. Local billing, inventory, customer, supplier, purchase, quotation, challan, expense, reporting and JSON backup workflows are designed to work on-device.

Optional network features are separate integrations:
- Firebase Authentication and Google Sign-In for account access.
- Cloud Firestore for conflict-aware cloud snapshot sync.
- Cloudflare Worker + D1 + Razorpay for online payment order creation and verification.
- GST e-invoice/e-way bill endpoints are explicit placeholders (HTTP 501); no live GST provider integration is included.

The RIDER Smart Assistant uses local rules and business records. It is not generative AI and requires no AI API key.

## 2. Included modules

### 2.1 Customers and business profile
Create, search, edit and delete customers; store contact, address and tax details; maintain business profile details locally; view customer invoice history.

### 2.2 Sales invoices and payments
Create/edit/duplicate/delete invoices with multiple line items, quantity, unit price, tax/GST, discount, due date and notes. Record full or partial payments, payment method and notes. Track paid, partial, unpaid and overdue states. Generate/share invoice PDFs and payment reminders.

### 2.3 Product inventory and barcode
Maintain SKU, barcode, unit, stock and low-stock threshold. Scan barcodes to add matching products to invoice lines. Invoice create/edit/delete workflows update linked stock. Products referenced by invoice or purchase history are protected against unsafe deletion.

### 2.4 Suppliers and purchases
Manage supplier details and multi-item purchase invoices. Purchase save updates linked inventory in a database transaction. Deletion reverses received stock only when safe; otherwise it is blocked.

### 2.5 Expenses, quotations and challans
Record categorized expenses. Create multi-item quotations and convert them into invoices. Create itemized delivery challans and convert them into invoice drafts; converted challans cannot be edited or converted twice.

### 2.6 Reports and assistant
Operational summaries include recorded sales, payments, outstanding amounts, sales/purchase tax totals and expenses. Date filters use invoice issue dates, purchase dates and expense dates; payment totals follow the invoice-date range, not individual payment receipt dates. These are not official GST returns or tax advice.

The assistant highlights overdue/upcoming follow-ups and low stock from local data. It does not send business data to an AI service.

### 2.7 Backup and restore
JSON export/import includes business profile, customers, products, invoices/items, payments, suppliers, purchases/items, expenses, quotations/items and delivery challans/items. Restore validates identifiers, required text, monetary ranges, references and totals before replacing local records. Backup files contain sensitive business/customer data; store them securely.

## 3. Prerequisites

Install:
- Android Studio (current stable version compatible with SDK 36)
- JDK 17
- Android SDK Platform 36 and Build Tools 36.0.0
- Gradle 8.9 (the CI workflow uses this version)
- An Android 7.0+ device/emulator for runtime testing

For optional cloud/payment services, also create your own Firebase project and (if enabling payments) Cloudflare account with D1 plus Razorpay account.

## 4. Install the source project

1. Download/clone the repository.
2. Open the repository root in Android Studio.
3. Set Gradle JDK to 17.
4. Install SDK Platform 36 and Build Tools 36.0.0 from SDK Manager.
5. Complete Firebase setup in section 5 and place your own `app/google-services.json` before Gradle sync/build. The seller's Firebase configuration is not distributed.
6. Sync Gradle.
7. Connect an Android 7.0+ device or start an emulator.
8. Run the `app` configuration from Android Studio.

Debug build:

```bash
gradle :app:assembleDebug
```

Debug APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

The app initializes Firebase Authentication during startup and includes Google Sign-In/cloud features. A valid buyer-owned Firebase Android configuration is required. Enable the Google provider and register the release certificate SHA-1 fingerprint.

## 5. Firebase and Google Sign-In setup

### 5.1 Create Firebase project and Android app
1. In Firebase Console, create a new project owned by you.
2. Add an Android app with package/application ID exactly `com.rider.invoxa`.
3. Download the generated `google-services.json`.
4. Put it at `app/google-services.json`. This path is git-ignored. Never commit it to a public repository.
5. In Firebase Console → Authentication → Sign-in method, enable **Google**.
6. In Project settings → Your apps, register SHA-1 fingerprints for every signing certificate used (debug and release).
7. If Google sign-in fails, confirm package name, SHA-1, enabled Google provider and the Web OAuth client ID generated in the downloaded configuration.

### 5.2 Get SHA-1 fingerprints
For your debug keystore:

```bash
keytool -list -v -alias androiddebugkey -keystore "$HOME/.android/debug.keystore" -storepass android
```

For your release keystore, use the alias and keystore path you created (keytool will prompt for the password):

```bash
keytool -list -v -keystore /absolute/path/to/your-upload-key.jks -alias YOUR_KEY_ALIAS
```

Copy the SHA-1 fingerprint into Firebase Android app settings. Download the updated `google-services.json` after changing Firebase app/OAuth configuration.

### 5.3 Firestore rules
Review the root `firestore.rules`. It scopes backup document reads/writes to the authenticated owner UID, restricts the expected snapshot fields and size, and denies all other document access. Deploy only to your own Firebase project:

```bash
firebase login
firebase use YOUR_FIREBASE_PROJECT_ID
firebase deploy --only firestore:rules
```

Verify the deployed rules in Firebase Console. Cloud sync uses the authenticated user's `users/{uid}/backups/latest` document. The current rules intentionally deny client-side deletion; provide a separately reviewed deletion/admin process before production if required.

### 5.4 Firebase configuration safety
`google-services.json` contains Android Firebase project identifiers, OAuth client IDs and an API key. The Android API key is not a server secret, but it must be restricted in Google Cloud to the required APIs and Android package/signing fingerprints. Never put Firebase Admin SDK service-account private keys in the app. Keep the real `google-services.json` out of public Git.

### 5.5 Cloud sync acceptance test
Before representing cloud sync as production-ready, test with a real Firebase project and two Android installations:
1. Sign in with a Google account on device A.
2. Create customer, product and invoice records; request sync and confirm the Firestore snapshot is updated.
3. Install the same build on device B and sign in as the same account.
4. Restore the cloud snapshot and confirm supported records and relationships appear.
5. Change data independently on both devices, run sync and confirm conflict detection is shown.
6. Choose each conflict resolution option and verify the resulting records on both devices.
7. Sign out and confirm background sync does not access cloud data.
8. Review Firestore rules and Firebase Authentication logs for errors.

A signed APK build or a test that checks only signed-out behavior does not prove authenticated cross-device sync. Keep evidence of this acceptance test with the release QA record.

## 6. Release keystore and GitHub Actions signing

Create a unique upload keystore and keep at least two secure backups. Losing it may prevent updates to an app already published under the same signing identity.

```bash
keytool -genkeypair -v -keystore rider-billing-upload.jks -alias riderbilling -keyalg RSA -keysize 2048 -validity 10000
```

Set local environment variables before building:

- `ANDROID_KEYSTORE_PATH` — absolute path to the keystore file
- `ANDROID_KEYSTORE_PASSWORD` — keystore password
- `ANDROID_KEY_ALIAS` — alias (example above: `riderbilling`)
- `ANDROID_KEY_PASSWORD` — key password

Linux/macOS example:

```bash
export ANDROID_KEYSTORE_PATH="$HOME/secure/rider-billing-upload.jks"
export ANDROID_KEYSTORE_PASSWORD="YOUR_STORE_PASSWORD"
export ANDROID_KEY_ALIAS="riderbilling"
export ANDROID_KEY_PASSWORD="YOUR_KEY_PASSWORD"
gradle :app:assembleRelease :app:bundleRelease
```

Windows PowerShell example:

```powershell
$env:ANDROID_KEYSTORE_PATH = "C:\secure\rider-billing-upload.jks"
$env:ANDROID_KEYSTORE_PASSWORD = "YOUR_STORE_PASSWORD"
$env:ANDROID_KEY_ALIAS = "riderbilling"
$env:ANDROID_KEY_PASSWORD = "YOUR_KEY_PASSWORD"
gradle :app:assembleRelease :app:bundleRelease
```

Outputs:
- APK: `app/build/outputs/apk/release/app-release.apk`
- AAB: `app/build/outputs/bundle/release/app-release.aab`

If signing variables are absent, the release build may be unsigned. Verify with Android SDK Build Tools `apksigner verify --verbose --print-certs` for APKs and `jarsigner -verify` for AABs. Do not submit unsigned artifacts. Do not share your keystore or passwords with a marketplace buyer.

### 6.1 GitHub Actions signed release
For your own private repository, add Actions secrets:
- `ANDROID_KEYSTORE_BASE64` — base64-encoded keystore bytes
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

The Android workflow decodes the keystore into the runner's temporary directory, builds both release APK and AAB, verifies their signatures, and uploads them as `R-Billing-release-signed`. Run it from Actions → Android APK and AAB build → Run workflow. The workflow fails if any required signing secret is missing; it never uploads unsigned files as a signed release. Never add these values to tracked files or logs.

## 7. Optional Razorpay online payments

Online payments are not turnkey for a buyer. They require your own Worker deployment, D1 database, Firebase project and Razorpay account. Do not enable/advertise online payments until test-mode end-to-end verification is complete.

### 7.1 Deploy Cloudflare Worker
1. Install Node.js 22 and npm.
2. From the repository's `worker/` directory run:

```bash
npm install
npx wrangler login
npx wrangler d1 create r-billing
```

3. Copy the returned D1 database ID into `worker/wrangler.toml` (replace the placeholder). Keep the database name/binding consistent with `DB`.
4. Apply schema and deploy:

```bash
npm run db:migrate
npm run deploy
```

5. Set the Worker variable `FIREBASE_PROJECT_ID` to your Firebase project ID in Cloudflare Worker settings. This must match the project used by the Android app.
6. In Worker Settings → Variables and Secrets, add these as **Secrets**, never plain variables:
   - `RAZORPAY_KEY_ID` — Razorpay test key ID
   - `RAZORPAY_KEY_SECRET` — Razorpay test key secret
   - `RAZORPAY_WEBHOOK_SECRET` — separate webhook signing secret
7. Configure the Razorpay webhook URL as `https://YOUR-WORKER-DOMAIN/razorpay/webhook`; subscribe to `payment.captured`, `payment.failed` and `order.paid`.
8. Test order creation, checkout, server verification, webhook verification and duplicate-event handling in Razorpay Test Mode.

### 7.2 Point Android app to your Worker
Set the Gradle property `R_BILLING_API_BASE_URL` in your user-level Gradle properties file (`~/.gradle/gradle.properties` or the equivalent Windows Gradle user home):

```properties
R_BILLING_API_BASE_URL=https://YOUR-WORKER-DOMAIN
```

Do not put private credentials in this property. It is only the public HTTPS API base URL. Rebuild after changing it.

### 7.3 Security requirements
- Keep Razorpay secrets in Cloudflare Worker Secrets only.
- The Worker verifies Firebase ID tokens, order ownership, payment signatures, captured status, amount and currency.
- Keep Firestore rules owner-scoped; do not deploy permissive test rules.
- Review CORS policy, rate limits, monitoring and provider requirements before production.
- Do not store payment credentials in Android source, `BuildConfig`, `google-services.json`, GitHub commits or the APK.
- Use Razorpay Test Mode until the full flow has been tested and approved.

## 8. GST integration status

The Worker routes `POST /gst/einvoice` and `POST /gst/ewaybill` deliberately return HTTP 501 placeholder responses. No authorised GSP/ASP has been selected and no live provider contract, authentication or production submission is implemented. Local tax calculations/reports are not GST portal filing. Do not list live e-invoice/e-way bill submission as an available feature.

## 9. Customization guide

### App name and branding
- Launcher/app label: `app/src/main/AndroidManifest.xml` (`android:label`)
- Launcher artwork: `app/src/main/res/drawable/ic_launcher.png`
- UI branding and theme: `app/src/main/java/com/rider/invoxa/RiderDesignScreens.kt`, `MainActivity.kt`, and `OperationsScreen.kt`
- Bundled fonts and corresponding OFL licence files are under `app/src/main/res/font/` and `app/src/main/assets/licenses/`.



## Startup splash screen
- **Splash UI, branding & text:** `app/src/main/java/com/rider/invoxa/RiderDesignScreens.kt` madhil `@Composable fun RiderRoyalSplashScreen()` (lines 285–326) edit kara. Brand text (`"R I D E R"`, `"R"`, `"R-BILLING"`), subtitle (`"ROYAL BUSINESS MANAGEMENT"`, `"YOUR BUSINESS. YOUR CONTROL."`), accent color (`gold = Color(0xFFD5B36A)`), aani gradient badlu shakta.
- **Splash trigger & duration:** `app/src/main/java/com/rider/invoxa/MainActivity.kt` (lines 232–233 aani 332–334) madhil `LaunchedEffect(Unit)` madhla `delay(1900)` badlun duration adjust kara, kinva `showRoyalSplash` check kadhun splash skip kara.
- **Pre-Compose window theme:** `app/src/main/AndroidManifest.xml` madhil `android:theme="@android:style/Theme.Material.Light.NoActionBar"` edit kara.

## Customer-facing strings
Ya project madhe `app/src/main/res/values/strings.xml` nahi. Customer-facing text khalil files madhe aahe:
- **App / Launcher name:** `app/src/main/AndroidManifest.xml` (`android:label="R-Billing"`).
- **In-app UI strings:** Jetpack Compose `Text(...)` aani Kotlin string literals:
  - `app/src/main/java/com/rider/invoxa/MainActivity.kt`
  - `app/src/main/java/com/rider/invoxa/RiderDesignScreens.kt`
  - `app/src/main/java/com/rider/invoxa/OperationsScreen.kt`
  - `app/src/main/java/com/rider/invoxa/RiderTools.kt`

### Application ID / package name
Change `namespace` and `applicationId` in `app/build.gradle.kts`, then refactor Kotlin package declarations/directories and test package paths consistently. Register the new application ID as a separate Android app in Firebase, download a matching `google-services.json`, and re-register SHA fingerprints. Update Worker/Firebase configuration and any marketplace metadata. Do this before first production release; changing application ID after publishing creates a different Android app.

### API / Worker endpoint
Use the `R_BILLING_API_BASE_URL` Gradle property described above. Deploy your own Worker and configure its Firebase project ID and D1 binding.

### Versioning
Increment `versionCode` for every Android update and set the user-visible `versionName` in `app/build.gradle.kts`.

### Business terminology and tax behavior
Review the invoice, purchase, quotation, challan and report calculations before changing tax behavior. Local tax summaries are operational values, not certified tax advice or official returns.


## 10. Tests and verification

Worker checks (from `worker/`):

```bash
npm install
npm run check
npm test
```

Android checks (from repository root, with Firebase config and Android SDK installed):

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
gradle :app:assembleDebugAndroidTest
```

Run instrumentation tests on a real device/emulator, including API 30, 35 and 36 where available. Manually verify Google sign-in, offline billing, camera barcode scan, PDF sharing, JSON backup/restore, cloud conflict handling and payment test flow. A source commit or successful compile alone is not proof that all device flows work.

## 11. Privacy, marketplace and distribution checklist

Before publishing your own branded binary/listing:
- Replace all seller branding and contact details where appropriate.
- Review `PRIVACY_POLICY.md`: it currently identifies the original developer and support contacts. A buyer/operator must replace these with their own accurate legal identity, monitored support/privacy contact and public policy URL.
- Publish the policy at the stated URL and ensure it matches the services you actually enable.
- Complete Google Play Data safety and marketplace privacy/security declarations truthfully.
- Include third-party dependency/font notices and verify redistribution rights for every asset.
- Configure Firebase, Cloudflare, Razorpay and signing under accounts you control.
- Remove test data, test credentials and debug-only artifacts from the final distribution.
- Test the signed release build on supported Android versions.
- Do not claim generative AI, live GST filing or active payments unless those integrations are actually configured and verified.

## 12. Troubleshooting

- **Google Sign-In returns DEVELOPER_ERROR / code 10:** check package ID, SHA-1 for the exact signing key, Google provider enablement and Web OAuth client ID; download fresh `google-services.json`.
- **Firebase default app missing:** verify `app/google-services.json` exists and matches `com.rider.invoxa`; sync/rebuild.
- **Cloud sync permission denied:** deploy the included owner-scoped Firestore rules to the correct Firebase project and sign in.
- **Payment API unreachable:** confirm `R_BILLING_API_BASE_URL`, Worker deployment, D1 binding and HTTPS URL.
- **Payment order creation fails:** confirm Firebase token validation, Worker `FIREBASE_PROJECT_ID`, D1 migration and Razorpay test secrets.
- **Release output unsigned:** verify all four local signing environment variables and the keystore path/alias/password.
- **GST endpoints return 501:** expected until an authorised provider integration is separately implemented.

## 13. Third-party components

The app uses AndroidX/Jetpack Compose, Firebase Android SDK, Google Play Services Auth, Room, WorkManager, ZXing Android Embedded, Razorpay Checkout and bundled fonts. Review the exact dependency versions and upstream licences before redistribution. Font OFL notices are included in `app/src/main/assets/licenses/`.

## 14. Support

This source package is supplied by the marketplace seller. Replace this section with your own support channel in any redistributed documentation. Do not publish the seller's private credentials or signing material.
