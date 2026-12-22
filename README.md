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
- Invoice PDF generation, invoice-detail sharing and customer payment-reminder message sharing.
- Duplicate an existing invoice into a fresh unpaid invoice with a new invoice number.
- Product inventory with editable stock quantity, SKU, unit and configurable low-stock threshold.
- Low-stock dashboard counts and stock alerts.
- RIDER Smart Assistant with offline, rule-based outstanding, overdue-payment and low-stock insights; it does not use a generative AI model or API key.
- JSON backup export and restore using Android document picker, including product inventory.
- Local Room database; core workflows work offline.

## Data and privacy
- Customer and invoice records are stored locally in the app's Room/SQLite database.
- Database migrations preserve existing invoice records when adding payment tracking and the product inventory table.
- Inventory quantities are maintained manually; invoice line items are not yet linked to inventory for automatic stock deduction.
- Backup files contain business/customer/invoice data. Store exported backups securely and only share them with trusted recipients.

## Technology
- Kotlin and native Android.
- Jetpack Compose and Material 3.
- Room with SQLite.
- Minimum Android version: Android 7.0 (API 24).
- Application ID: com.rider.invoxa.

## Build
Open the project in Android Studio with Android SDK 35 installed, sync Gradle, then build the app using the debug variant.

## Assistant scope
The current RIDER Smart Assistant uses local rules and saved app data to surface payment and stock insights. It is not a generative AI model, and it requires no cloud service or API key.
