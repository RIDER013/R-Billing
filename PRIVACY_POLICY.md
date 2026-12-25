# R-Billing Privacy Policy

**Last updated:** 25 December 2026

**Public policy URL:** https://github.com/RIDER013/R-Billing/blob/main/PRIVACY_POLICY.md

## 1. Who operates R-Billing

R-Billing is developed and provided by **Nilesh Chintaman Deshmukh**, using the brands **RIDER0613**, **RIDER**, and **Ridergeming** ("we", "us" or "our").

- **Developer / legal name:** Nilesh Chintaman Deshmukh
- **Brand names:** RIDER0613, RIDER, Ridergeming
- **Support and privacy email:** ridergeming170@gmail.com
- **Support phone:** +91 9022702144
- **Public privacy-policy URL:** https://github.com/RIDER013/R-Billing/blob/main/PRIVACY_POLICY.md

## 2. Information handled by the app

Depending on the features you choose to use, R-Billing may handle:

- **Business records:** business name, address, phone number and GSTIN/tax details entered in the business profile.
- **Customer and supplier records:** names, phone numbers, email addresses, addresses and tax identifiers entered by the user.
- **Business transactions:** invoice and quotation details, line items, amounts, tax/discount totals, payments, purchases, inventory, expenses and delivery challans.
- **Account information:** email address and Firebase account identifier when you create or sign in to an account. Google Sign-In is handled through Firebase Authentication; R-Billing does not receive or store your Google account password as ordinary app data.
- **Cloud backup data:** when signed in and using cloud sync, the app uploads a JSON snapshot of the supported business records to the signed-in user's Firestore backup location.
- **Online payment metadata:** when online payments are configured and used, the backend processes invoice reference, order ID, amount, currency, payment status and payment identifiers for verification and reconciliation.
- **Support messages:** information you choose to include when contacting support.

## 3. Where information is stored and shared

### On your device

Core billing and business records are stored in the app's local Room/SQLite database. The business profile is stored in app preferences. You can export a JSON backup or share invoice/report content using Android's sharing and file-picker features. Files you export or share are handled by the destination you select.

### Firebase

If you create an account or use cloud backup/sync, Firebase Authentication is used for Google Sign-In and Cloud Firestore stores the account's cloud backup snapshot. Firestore access rules are intended to restrict each user's backup to that authenticated user. Firebase processes data under Google's applicable terms and privacy documentation.

### Cloudflare

The R-Billing Cloudflare Worker authenticates requests using Firebase ID tokens and uses Cloudflare D1 to store payment-order metadata needed for order ownership and payment verification. This includes the account identifier, invoice reference, amount, currency, Razorpay order/payment identifiers and payment status.

### Razorpay

If online payments are enabled, the app opens Razorpay Checkout and the backend communicates with Razorpay to create and verify orders/payments. Payment credentials and sensitive payment-entry information are handled by Razorpay's payment flow; R-Billing does not intentionally collect or store card numbers, CVV or UPI PINs. Razorpay processes payment information under its own terms and privacy policy.

**Current configuration notice:** Razorpay API keys and webhook secret have not been configured in the current project setup, so online payments are not operational until the operator completes and tests that configuration. Live GST e-invoice/e-way bill provider integration is also not configured.

## 4. Camera permission

Camera access is used only when you start barcode scanning. It is not required for ordinary billing, and the app does not need camera access for account sign-in or cloud backup.

## 5. Why information is used

Information is used to provide the app's billing, inventory, reporting, backup/sync and (when configured) payment-verification features; maintain account security; prevent duplicate or invalid payment recording; respond to support requests; and maintain the service.

## 6. Data retention and deletion

Local records remain on the device until you delete them or remove the app, subject to Android/device backup behavior. Exported files remain wherever you save or share them.

Cloud backup snapshots and payment records may remain in Firebase, Cloudflare or payment-provider systems while needed to provide the service, meet security requirements or satisfy applicable legal obligations. The current Firestore rules do not allow clients to delete cloud backup documents directly. To request review or deletion of account-linked cloud data, contact **ridergeming170@gmail.com** or call **+91 9022702144**. Provider-held payment records are also subject to the provider's retention obligations and policies.

## 7. Security

We use platform services and access controls, including authenticated Firebase access, owner-scoped Firestore rules, authenticated Worker endpoints and server-side payment verification. No electronic storage or transmission method is guaranteed to be completely secure. Keep your device protected and do not share exported backups or account credentials with untrusted people.

## 8. Children's privacy

R-Billing is a business billing tool and is not designed to target children. If you believe a child has provided personal information to the service, contact **ridergeming170@gmail.com** so the concern can be reviewed.

## 9. Third-party services

Use of Firebase/Google, Cloudflare and Razorpay is subject to the applicable third-party terms and privacy policies. Their services may process information under their own privacy practices.

## 10. Changes to this policy

We may update this policy when app features, providers or legal requirements change. The updated date will be shown at the top of this page.

## 11. Contact

For privacy questions, data requests or support, contact:

**Nilesh Chintaman Deshmukh**  
Brands: **RIDER0613 | RIDER | Ridergeming**  
Email: **ridergeming170@gmail.com**  
Phone: **+91 9022702144**
