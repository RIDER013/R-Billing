# R-Billing by RIDER

R-Billing is an offline-first native Android billing and small-business operations app.

## Features

- Customer records with name, phone, email, address and tax number; search and customer-wise invoice history.
- Create, edit, duplicate and delete invoices with multiple line items, GST/tax, discount, due dates and notes.
- Full and partial payment tracking with payment methods, payment history, balance and overdue status.
- Invoice PDF generation, invoice sharing and payment reminder sharing.
- Product inventory with SKU, barcode, unit, stock quantity and configurable low-stock threshold.
- Barcode scanning from the invoice editor to add a matching inventory product as a bill item.
- Purchase invoices with multiple item lines, supplier links, purchase date, notes, GST, discount and paid/due amounts; received purchase quantities update inventory atomically and purchase details can be shared as text.
- Supplier records with contact and GSTIN details; add, edit and delete.
- Expense records with category, amount, date, payment method and notes; add, edit and delete.
- Multi-item quotations with issue/valid-until dates, notes, tax and discount totals; edit, share as text and convert a quotation into an invoice.
- Delivery challans with customers, reference/order number, notes and multiple item lines; edit, share challan details as text and create a linked invoice after entering selling prices.
- Business summary reports with optional from/to date filters for invoice-date sales, purchase-date purchases and expense-date expenses, including payments recorded against filtered invoices, outstanding amounts, GST totals and expenses; share the report summary as text.
- RIDER Smart Assistant with offline, rule-based outstanding, overdue-payment and low-stock insights. It is not a generative AI model.
- JSON backup export and restore for customers, products, invoices, payments, suppliers, purchases, expenses, quotations and delivery challans.
- Local Room/SQLite storage; core billing and operations do not require an API key or account.

## Data and privacy

- Business data is stored locally in the app's Room/SQLite database.
- Camera access is used only when the user starts barcode scanning.
- Exported JSON backup files contain business and customer information. Keep them secure and share only with trusted recipients.
- The reports screen shows recorded totals; it is not an official GST return or tax filing service.

## Technology

- Native Kotlin Android app.
- Jetpack Compose and Material 3.
- Room with SQLite.
- Minimum Android: Android 7.0 (API 24).
- Compile/target SDK: 36.
- Java 17; Gradle 8.9.
- Application ID: `com.rider.invoxa`.

## Build and test

- Debug APK: `gradle :app:assembleDebug`
- Release APK: `gradle :app:assembleRelease` (release signing environment variables are required).
- Instrumented feature tests on a running Android 16 / API 36 emulator: `gradle :app:connectedDebugAndroidTest`.

## External integrations not enabled

- Automatic cloud or multi-device sync is not included. The current data-transfer option is manual JSON backup and restore.
- Live GST e-invoice and e-way bill submission is not included. Official integration requires an authorised GSP/ASP or provider, account credentials and a configured backend. R-Billing does not claim to submit documents to the GST portal.
- The Smart Assistant is rule-based and offline; it does not call a hosted generative AI service.
