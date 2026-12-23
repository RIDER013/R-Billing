import {
  Customer,
  Product,
  Invoice,
  InvoiceItem,
  Supplier,
  PurchaseInvoice,
  PurchaseItem,
  Expense,
  Quotation,
  QuotationItem,
  DeliveryChallan,
  DeliveryChallanItem,
  Payment,
  BusinessProfile
} from './types';

export function rupees(paise: number): string {
  return '₹' + (paise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

export function formatPaise(val: string): number {
  const num = parseFloat(val);
  if (isNaN(num) || num < 0) return 0;
  return Math.round(num * 100);
}

export function formatDate(timestamp: number): string {
  if (!timestamp) return '';
  const d = new Date(timestamp);
  return d.toISOString().split('T')[0];
}

export function parseDate(dateStr: string): number {
  if (!dateStr) return Date.now();
  const d = new Date(dateStr);
  return isNaN(d.getTime()) ? Date.now() : d.getTime();
}

const STORAGE_KEYS = {
  CUSTOMERS: 'rbilling_customers',
  PRODUCTS: 'rbilling_products',
  INVOICES: 'rbilling_invoices',
  INVOICE_ITEMS: 'rbilling_invoice_items',
  SUPPLIERS: 'rbilling_suppliers',
  PURCHASE_INVOICES: 'rbilling_purchase_invoices',
  PURCHASE_ITEMS: 'rbilling_purchase_items',
  EXPENSES: 'rbilling_expenses',
  QUOTATIONS: 'rbilling_quotations',
  QUOTATION_ITEMS: 'rbilling_quotation_items',
  CHALLANS: 'rbilling_challans',
  CHALLAN_ITEMS: 'rbilling_challan_items',
  PAYMENTS: 'rbilling_payments',
  BUSINESS_PROFILE: 'rbilling_business_profile'
};

export const defaultProfile: BusinessProfile = {
  name: 'Rider Motors & Spares',
  address: '104, Industrial Estate, Main Road, Bengaluru',
  phone: '+91 98765 43210',
  gstin: '29AAAAA0000A1Z5'
};

const initialCustomers: Customer[] = [
  { id: 1, name: 'Apex Auto Garage', phone: '9822112233', email: 'apex@garage.in', address: 'MG Road, Bangalore', taxNumber: '29BBBBB1111B1Z2', createdAt: Date.now() - 86400000 * 5 },
  { id: 2, name: 'Siddharth Traders', phone: '9711223344', email: 'siddharth@traders.com', address: 'Commercial Street, Bangalore', taxNumber: '29CCCCC2222C1Z9', createdAt: Date.now() - 86400000 * 3 }
];

const initialProducts: Product[] = [
  { id: 1, name: 'Heavy Duty Brake Pad Set', sku: 'BP-01', barcode: '8901234567891', unitPricePaise: 125000, costPricePaise: 90000, stockQuantity: 24, lowStockThreshold: 5, category: 'Spares', createdAt: Date.now() },
  { id: 2, name: 'Synthetic Engine Oil 10W40 1L', sku: 'OIL-1040', barcode: '8901234567892', unitPricePaise: 65000, costPricePaise: 48000, stockQuantity: 3, lowStockThreshold: 10, category: 'Lubricants', createdAt: Date.now() },
  { id: 3, name: 'Alloy Chain Sprocket Kit', sku: 'CSK-99', barcode: '8901234567893', unitPricePaise: 280000, costPricePaise: 210000, stockQuantity: 12, lowStockThreshold: 4, category: 'Transmission', createdAt: Date.now() }
];

const initialSuppliers: Supplier[] = [
  { id: 1, name: 'Global Spares Hub', phone: '9900112233', email: 'sales@globalspares.in', address: 'Peenya Industrial Area, Bangalore', gstin: '29DDDDD4444D1Z8', createdAt: Date.now() }
];

const initialInvoices: Invoice[] = [
  { id: 1, invoiceNumber: 'INV-1001', customerId: 1, issueDate: Date.now() - 86400000 * 2, dueDate: Date.now() + 86400000 * 5, subtotalPaise: 250000, taxPaise: 45000, discountPaise: 10000, totalPaise: 285000, paidPaise: 285000, notes: 'Paid via UPI. Thank you for your business!', status: 'PAID', createdAt: Date.now() - 86400000 * 2 }
];

const initialInvoiceItems: InvoiceItem[] = [
  { id: 1, invoiceId: 1, description: 'Heavy Duty Brake Pad Set', quantity: 2, unitPricePaise: 125000, lineTotalPaise: 250000, productId: 1 }
];

const initialPayments: Payment[] = [
  { id: 1, invoiceId: 1, amountPaise: 285000, paidAt: Date.now() - 86400000 * 2, method: 'UPI', note: 'Online UPI transfer ref #983274' }
];

const initialExpenses: Expense[] = [
  { id: 1, title: 'Shop Electricity Bill', category: 'Utilities', amountPaise: 345000, expenseDate: Date.now() - 86400000 * 4, paymentMethod: 'Bank transfer', note: 'Monthly BESCOM bill' }
];

export function loadStorage<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw);
  } catch {
    return fallback;
  }
}

export function saveStorage<T>(key: string, data: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(data));
  } catch (e) {
    console.error('Storage save error:', e);
  }
}

export function getAppData() {
  return {
    customers: loadStorage<Customer[]>(STORAGE_KEYS.CUSTOMERS, initialCustomers),
    products: loadStorage<Product[]>(STORAGE_KEYS.PRODUCTS, initialProducts),
    invoices: loadStorage<Invoice[]>(STORAGE_KEYS.INVOICES, initialInvoices),
    invoiceItems: loadStorage<InvoiceItem[]>(STORAGE_KEYS.INVOICE_ITEMS, initialInvoiceItems),
    suppliers: loadStorage<Supplier[]>(STORAGE_KEYS.SUPPLIERS, initialSuppliers),
    purchaseInvoices: loadStorage<PurchaseInvoice[]>(STORAGE_KEYS.PURCHASE_INVOICES, []),
    purchaseItems: loadStorage<PurchaseItem[]>(STORAGE_KEYS.PURCHASE_ITEMS, []),
    expenses: loadStorage<Expense[]>(STORAGE_KEYS.EXPENSES, initialExpenses),
    quotations: loadStorage<Quotation[]>(STORAGE_KEYS.QUOTATIONS, []),
    quotationItems: loadStorage<QuotationItem[]>(STORAGE_KEYS.QUOTATION_ITEMS, []),
    challans: loadStorage<DeliveryChallan[]>(STORAGE_KEYS.CHALLANS, []),
    challanItems: loadStorage<DeliveryChallanItem[]>(STORAGE_KEYS.CHALLAN_ITEMS, []),
    payments: loadStorage<Payment[]>(STORAGE_KEYS.PAYMENTS, initialPayments),
    businessProfile: loadStorage<BusinessProfile>(STORAGE_KEYS.BUSINESS_PROFILE, defaultProfile)
  };
}

export function persistAppData(data: {
  customers?: Customer[];
  products?: Product[];
  invoices?: Invoice[];
  invoiceItems?: InvoiceItem[];
  suppliers?: Supplier[];
  purchaseInvoices?: PurchaseInvoice[];
  purchaseItems?: PurchaseItem[];
  expenses?: Expense[];
  quotations?: Quotation[];
  quotationItems?: QuotationItem[];
  challans?: DeliveryChallan[];
  challanItems?: DeliveryChallanItem[];
  payments?: Payment[];
  businessProfile?: BusinessProfile;
}) {
  if (data.customers) saveStorage(STORAGE_KEYS.CUSTOMERS, data.customers);
  if (data.products) saveStorage(STORAGE_KEYS.PRODUCTS, data.products);
  if (data.invoices) saveStorage(STORAGE_KEYS.INVOICES, data.invoices);
  if (data.invoiceItems) saveStorage(STORAGE_KEYS.INVOICE_ITEMS, data.invoiceItems);
  if (data.suppliers) saveStorage(STORAGE_KEYS.SUPPLIERS, data.suppliers);
  if (data.purchaseInvoices) saveStorage(STORAGE_KEYS.PURCHASE_INVOICES, data.purchaseInvoices);
  if (data.purchaseItems) saveStorage(STORAGE_KEYS.PURCHASE_ITEMS, data.purchaseItems);
  if (data.expenses) saveStorage(STORAGE_KEYS.EXPENSES, data.expenses);
  if (data.quotations) saveStorage(STORAGE_KEYS.QUOTATIONS, data.quotations);
  if (data.quotationItems) saveStorage(STORAGE_KEYS.QUOTATION_ITEMS, data.quotationItems);
  if (data.challans) saveStorage(STORAGE_KEYS.CHALLANS, data.challans);
  if (data.challanItems) saveStorage(STORAGE_KEYS.CHALLAN_ITEMS, data.challanItems);
  if (data.payments) saveStorage(STORAGE_KEYS.PAYMENTS, data.payments);
  if (data.businessProfile) saveStorage(STORAGE_KEYS.BUSINESS_PROFILE, data.businessProfile);
}
