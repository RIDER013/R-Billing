export interface Customer {
  id: number;
  name: string;
  phone: string;
  email: string;
  address: string;
  taxNumber: string;
  createdAt: number;
}

export interface Product {
  id: number;
  name: string;
  sku: string;
  barcode: string;
  unitPricePaise: number;
  costPricePaise: number;
  stockQuantity: number;
  lowStockThreshold: number;
  category: string;
  createdAt: number;
}

export interface InvoiceItem {
  id: number;
  invoiceId: number;
  description: string;
  quantity: number;
  unitPricePaise: number;
  lineTotalPaise: number;
  productId: number | null;
}

export interface Invoice {
  id: number;
  invoiceNumber: string;
  customerId: number | null;
  issueDate: number;
  dueDate: number | null;
  subtotalPaise: number;
  taxPaise: number;
  discountPaise: number;
  totalPaise: number;
  paidPaise: number;
  notes: string;
  status: 'UNPAID' | 'PARTIAL' | 'PAID';
  createdAt: number;
}

export interface Supplier {
  id: number;
  name: string;
  phone: string;
  email: string;
  address: string;
  gstin: string;
  createdAt: number;
}

export interface PurchaseItem {
  id: number;
  purchaseInvoiceId: number;
  productId: number | null;
  description: string;
  quantity: number;
  unitPricePaise: number;
  lineTotalPaise: number;
}

export interface PurchaseInvoice {
  id: number;
  purchaseNumber: string;
  supplierId: number | null;
  purchaseDate: number;
  subtotalPaise: number;
  taxPaise: number;
  discountPaise: number;
  totalPaise: number;
  paidPaise: number;
  notes: string;
  createdAt: number;
}

export interface Expense {
  id: number;
  title: string;
  category: string;
  amountPaise: number;
  expenseDate: number;
  paymentMethod: string;
  note: string;
}

export interface QuotationItem {
  id: number;
  quotationId: number;
  description: string;
  quantity: number;
  unitPricePaise: number;
  lineTotalPaise: number;
}

export interface Quotation {
  id: number;
  quotationNumber: string;
  customerId: number | null;
  issueDate: number;
  validUntil: number | null;
  subtotalPaise: number;
  taxPaise: number;
  discountPaise: number;
  totalPaise: number;
  notes: string;
  convertedInvoiceId: number | null;
}

export interface DeliveryChallanItem {
  id: number;
  challanId: number;
  description: string;
  quantity: number;
  unit: string;
}

export interface DeliveryChallan {
  id: number;
  challanNumber: string;
  customerId: number | null;
  challanDate: number;
  reference: string;
  notes: string;
  convertedInvoiceId: number | null;
}

export interface Payment {
  id: number;
  invoiceId: number;
  amountPaise: number;
  paidAt: number;
  method: string;
  note: string;
}

export interface BusinessProfile {
  name: string;
  address: string;
  phone: string;
  gstin: string;
}
