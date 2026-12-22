# R-Billing by RIDER

R-Billing is an offline-first native Android billing app for small businesses and independent professionals.

## Features
- Customer records with name, phone, email, address and tax number.
- Customer search and customer-wise invoice history.
- Create, edit and delete invoices with multiple line items.
- Quantity, unit price, subtotal, GST/tax, discount and total calculations.
- Optional due date and invoice notes.
- Record full or partial payments with paid, partial and unpaid balance tracking.
- Dashboard showing customer count, invoice count, total billed, received and outstanding amounts.
- Business profile with business name, address, phone and GSTIN.
- Invoice PDF generation and sharing with business details, item lines, totals and payment balance.
- JSON backup export and restore using Android document picker.
- Local Room database; core workflows work offline.

## Data and privacy
- Customer and invoice records are stored locally in the app's Room/SQLite database.
- Database schema migration preserves existing invoice records when adding payment tracking.
- Backup files contain business/customer/invoice data. Store exported backups securely and only share them with trusted recipients.

## Technology
- Kotlin and native Android.
- Jetpack Compose and Material 3.
- Room with SQLite.
- Minimum Android version: Android 7.0 (API 24).
- Application ID: com.rider.invoxa.

## Build
Open the project in Android Studio with Android SDK 35 installed, sync Gradle, then build the app using the debug variant.

## AI support
No cloud AI or API-key requirement is included in this release. Local AI support should only be added after a compatible on-device model and device requirements are verified.
