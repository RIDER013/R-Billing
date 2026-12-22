# R-Billing — Product and Technical Documentation

**Product:** R-Billing  
**Brand:** RIDER  
**Application ID:** `com.rider.invoxa`  
**Project ID:** `RIDER-RB-20261221-001`

## 1. Product overview

R-Billing is a native Android billing and small-business operations app designed around local data storage. Customer, invoice, payment, inventory and business-operation records are stored in Room/SQLite. Core workflows do not require a user account, cloud service or API key.

## 2. Main modules

### 2.1 Customers and business profile
- Create, search, edit and delete customer records.
- Store phone, email, address and tax number.
- Store business name, address, phone and GSTIN locally.
- Open customer-wise invoice history.

### 2.2 Sales invoices and payments
- Create, edit, duplicate and delete invoices.
- Add multiple line items, quantity, unit price, tax/GST, discount, due date and notes.
- Record full or partial payments with payment method and note.
- Show paid, partial, unpaid and overdue states.
- Keep payment history per invoice.
- Generate and share invoice PDFs and invoice/payment reminder details.

### 2.3 Product inventory and barcode
- Maintain products with SKU, barcode, unit, stock and low-stock threshold.
- Show low-stock alerts and linked invoice sales quantities.
- Invoice editor can scan a barcode and add the matching inventory product as a bill line. The selling price remains editable and must be entered by the user.
- Invoice create/edit/delete workflows update linked product stock atomically.
- Products referenced by invoice or purchase history are protected from deletion.

### 2.4 Suppliers and purchases
- Create, edit and delete supplier records with contact and GSTIN details.
- Record purchase invoices with multiple item lines linked to suppliers and products.
- Store purchase date, notes, subtotal, GST/tax, discount, total, amount paid, due balance and item details.
- Purchase save increases linked inventory quantities in the same database transaction.
- Purchase deletion reverses the received quantities only when the current stock can be safely adjusted; otherwise deletion is blocked to protect stock integrity.
- Share purchase invoice details, line items, tax, discount, paid amount and due balance through Android text sharing.

### 2.5 Expenses
- Record expenses with title, category, amount, date, payment method and note.
- Add, edit and delete expense records; all fields are editable.
- Expense totals are included in the business summary report.

### 2.6 Quotations
- Create and edit multi-item quotations with customer, issue date, optional valid-until date, quantity, unit price, GST/tax, discount, notes and total.
- Share quotation details and line totals through Android text sharing.
- Convert a quotation into a new invoice while retaining its customer and financial line details.
- Converted quotation records store the resulting invoice ID.

### 2.7 Delivery challans
- Create, edit and delete delivery challans with customer, challan number, date, reference/order number, notes and multiple item description/quantity rows.
- Share challan details and item quantities through Android text sharing.
- Convert a challan into a linked invoice draft; review the customer and quantities, enter selling prices, optionally link inventory products, then save the invoice and conversion link atomically.
- Converted challans cannot be edited or converted again.
- Challan records and items are stored locally.

### 2.8 Reports
- Show recorded sales, payments received, outstanding balance, sales GST, purchase totals, purchase payments and dues, purchase GST, expenses and the difference between recorded sales and purchase GST.
- Optional from/to date filters apply to invoice issue dates, purchase dates and expense dates. Payments received are summed from invoices in the selected invoice-date range; they are not filtered by individual payment receipt date.
- Share the current report summary through Android text sharing.
- These summaries are operational records, not official GST returns or tax advice.

### 2.9 RIDER Smart Assistant
- Offline, rule-based insights from local invoice and product data.
- Highlights overdue and upcoming payment follow-ups, outstanding amounts and low-stock products.
- It is not a generative AI model and does not send business data to an AI API.

## 3. Backup and restore

The app exports and restores a JSON backup through Android's document picker. The backup includes:
- Business profile
- Customers
- Products, including barcodes
- Invoices and invoice items
- Payment records
- Suppliers
- Purchase invoices and purchase items
- Expenses
- Quotations and quotation items
- Delivery challans and challan items

Restore validates identifiers, required text, monetary ranges, item references and invoice totals before replacing local records. Older backup files without the newer optional operations arrays or barcode property remain readable where the older backup format is supported.

**Security note:** Backup files contain business and customer information. Store them securely and share them only with trusted recipients.

## 4. Technology and compatibility

- Kotlin, native Android and Jetpack Compose
- Material 3
- Room / SQLite
- Minimum SDK: 24 (Android 7.0)
- Compile SDK / Target SDK: 36
- Java 17
- Gradle 8.9
- Barcode scanning: ZXing Android Embedded
- No required backend for local billing and operations

## 5. Build and test

From the repository root:

```bash
gradle :app:assembleDebug
gradle :app:assembleRelease
gradle :app:connectedDebugAndroidTest
```

Release builds require the configured signing environment variables:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Instrumented tests run on an available Android emulator. The GitHub Actions workflow builds debug and signed release APKs, runs instrumented feature tests on an Android 16 / API 36 emulator, and performs a final app-launch smoke check.

## 6. External integrations and limitations

### Cloud sync
Automatic cloud and multi-device sync are not enabled. The current transfer mechanism is manual JSON backup and restore. A real sync implementation needs a selected backend, authentication, conflict-resolution rules and secure account configuration.

### Official GST e-invoice and e-way bill
Live submission to the GST system is not enabled. It requires an authorised GSP/ASP or integration provider, valid business credentials and a configured backend. Local tax calculations and summary reports must not be represented as official filing or portal submission.

### Smart Assistant
The assistant is a local rules-based helper, not a hosted or generative AI assistant.

## 7. Permissions

- Camera permission is requested for user-initiated barcode scanning.
- File access uses Android's document picker and scoped document URIs for backup export/restore.
