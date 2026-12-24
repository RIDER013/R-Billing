import React, { useState, useEffect } from 'react';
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
import { getAppData, persistAppData } from './storage';
import { Navbar } from './components/Navbar';
import { Dashboard } from './components/Dashboard';
import { CustomersView } from './components/CustomersView';
import { InventoryView } from './components/InventoryView';
import { InvoicesView } from './components/InvoicesView';
import { OperationsView } from './components/OperationsView';
import { AssistantView } from './components/AssistantView';
import { BusinessProfileView } from './components/BusinessProfileView';
import { CloudSyncView } from './components/CloudSyncView';

export function App() {
  const [currentTab, setTab] = useState<string>('home');
  const [data, setData] = useState(getAppData());

  const refreshData = () => {
    setData(getAppData());
  };

  // Customers Handlers
  const handleSaveCustomer = (customer: Customer) => {
    const exists = data.customers.some((c) => c.id === customer.id);
    const customers = exists
      ? data.customers.map((c) => (c.id === customer.id ? customer : c))
      : [customer, ...data.customers];
    persistAppData({ customers });
    refreshData();
  };

  const handleDeleteCustomer = (customer: Customer) => {
    if (!window.confirm(`Delete customer ${customer.name}?`)) return;
    const customers = data.customers.filter((c) => c.id !== customer.id);
    persistAppData({ customers });
    refreshData();
  };

  // Products Handlers
  const handleSaveProduct = (product: Product) => {
    const exists = data.products.some((p) => p.id === product.id);
    const products = exists
      ? data.products.map((p) => (p.id === product.id ? product : p))
      : [product, ...data.products];
    persistAppData({ products });
    refreshData();
  };

  const handleDeleteProduct = (product: Product) => {
    if (!window.confirm(`Delete product ${product.name}?`)) return;
    const products = data.products.filter((p) => p.id !== product.id);
    persistAppData({ products });
    refreshData();
  };

  // Invoices Handlers
  const handleSaveInvoice = (invoice: Invoice, newItems: InvoiceItem[]) => {
    const isExisting = data.invoices.some((inv) => inv.id === invoice.id);

    // If updating, filter out old items
    const filteredItems = data.invoiceItems.filter((item) => item.invoiceId !== invoice.id);
    const addedItemsWithId = newItems.map((item, idx) => ({
      ...item,
      id: item.id || Date.now() + idx,
      invoiceId: invoice.id
    }));

    const invoices = isExisting
      ? data.invoices.map((inv) => (inv.id === invoice.id ? invoice : inv))
      : [invoice, ...data.invoices];
    const invoiceItems = [...filteredItems, ...addedItemsWithId];

    // Update product stock quantities based on invoice items
    const products = [...data.products];
    addedItemsWithId.forEach((item) => {
      if (item.productId) {
        const prod = products.find((p) => p.id === item.productId);
        if (prod) {
          prod.stockQuantity = Math.max(0, prod.stockQuantity - item.quantity);
        }
      }
    });

    persistAppData({ invoices, invoiceItems, products });
    refreshData();
  };

  const handleDeleteInvoice = (invoiceId: number) => {
    const invoices = data.invoices.filter((inv) => inv.id !== invoiceId);
    const invoiceItems = data.invoiceItems.filter((item) => item.invoiceId !== invoiceId);
    const payments = data.payments.filter((p) => p.invoiceId !== invoiceId);
    persistAppData({ invoices, invoiceItems, payments });
    refreshData();
  };

  const handleRecordPayment = (invoiceId: number, amountPaise: number, method: string, note: string) => {
    const payment: Payment = {
      id: Date.now(),
      invoiceId,
      amountPaise,
      paidAt: Date.now(),
      method,
      note
    };
    const payments = [payment, ...data.payments];

    const invoices = data.invoices.map((inv) => {
      if (inv.id === invoiceId) {
        const paidPaise = inv.paidPaise + amountPaise;
        const status: 'PAID' | 'PARTIAL' = paidPaise >= inv.totalPaise ? 'PAID' : 'PARTIAL';
        return { ...inv, paidPaise, status };
      }
      return inv;
    });

    persistAppData({ payments, invoices });
    refreshData();
  };

  // Operations Handlers
  const handleAddSupplier = (supplier: Supplier) => {
    const suppliers = [supplier, ...data.suppliers];
    persistAppData({ suppliers });
    refreshData();
  };

  const handleDeleteSupplier = (supplier: Supplier) => {
    if (!window.confirm(`Delete supplier ${supplier.name}?`)) return;
    const suppliers = data.suppliers.filter((s) => s.id !== supplier.id);
    persistAppData({ suppliers });
    refreshData();
  };

  const handleAddExpense = (expense: Expense) => {
    const expenses = [expense, ...data.expenses];
    persistAppData({ expenses });
    refreshData();
  };

  const handleDeleteExpense = (expense: Expense) => {
    if (!window.confirm(`Delete expense ${expense.title}?`)) return;
    const expenses = data.expenses.filter((e) => e.id !== expense.id);
    persistAppData({ expenses });
    refreshData();
  };

  const handleAddPurchase = (purchase: PurchaseInvoice, newItems: PurchaseItem[]) => {
    const purchaseInvoices = [purchase, ...data.purchaseInvoices];
    const addedItems = newItems.map((item, idx) => ({ ...item, id: Date.now() + idx, purchaseInvoiceId: purchase.id }));
    const purchaseItems = [...addedItems, ...data.purchaseItems];

    // Restock products
    const products = [...data.products];
    addedItems.forEach((item) => {
      if (item.productId) {
        const prod = products.find((p) => p.id === item.productId);
        if (prod) {
          prod.stockQuantity += item.quantity;
        }
      }
    });

    persistAppData({ purchaseInvoices, purchaseItems, products });
    refreshData();
  };

  const handleDeletePurchase = (purchase: PurchaseInvoice) => {
    if (!window.confirm(`Delete purchase ${purchase.purchaseNumber}?`)) return;
    const purchaseInvoices = data.purchaseInvoices.filter((p) => p.id !== purchase.id);
    const purchaseItems = data.purchaseItems.filter((item) => item.purchaseInvoiceId !== purchase.id);
    persistAppData({ purchaseInvoices, purchaseItems });
    refreshData();
  };

  const handleAddQuotation = (quotation: Quotation, newItems: QuotationItem[]) => {
    const quotations = [quotation, ...data.quotations];
    const addedItems = newItems.map((item, idx) => ({ ...item, id: Date.now() + idx, quotationId: quotation.id }));
    const quotationItems = [...addedItems, ...data.quotationItems];
    persistAppData({ quotations, quotationItems });
    refreshData();
  };

  const handleDeleteQuotation = (quotation: Quotation) => {
    if (!window.confirm(`Delete quotation ${quotation.quotationNumber}?`)) return;
    const quotations = data.quotations.filter((q) => q.id !== quotation.id);
    const quotationItems = data.quotationItems.filter((item) => item.quotationId !== quotation.id);
    persistAppData({ quotations, quotationItems });
    refreshData();
  };

  const handleConvertQuotation = (quotation: Quotation) => {
    const qItems = data.quotationItems.filter((item) => item.quotationId === quotation.id);
    const invoiceId = Date.now();
    const invoice: Invoice = {
      id: invoiceId,
      invoiceNumber: `INV-${Math.floor(1000 + Math.random() * 9000)}`,
      customerId: quotation.customerId,
      issueDate: Date.now(),
      dueDate: Date.now() + 86400000 * 7,
      subtotalPaise: quotation.subtotalPaise,
      taxPaise: quotation.taxPaise,
      discountPaise: quotation.discountPaise,
      totalPaise: quotation.totalPaise,
      paidPaise: 0,
      notes: `Converted from quotation ${quotation.quotationNumber}`,
      status: 'UNPAID',
      createdAt: Date.now()
    };
    const invItems: InvoiceItem[] = qItems.map((qi, idx) => ({
      id: Date.now() + idx,
      invoiceId,
      description: qi.description,
      quantity: qi.quantity,
      unitPricePaise: qi.unitPricePaise,
      lineTotalPaise: qi.lineTotalPaise,
      productId: null
    }));

    const quotations = data.quotations.map((q) => (q.id === quotation.id ? { ...q, convertedInvoiceId: invoiceId } : q));
    const invoices = [invoice, ...data.invoices];
    const invoiceItems = [...invItems, ...data.invoiceItems];

    persistAppData({ quotations, invoices, invoiceItems });
    refreshData();
    alert(`Quotation successfully converted to Invoice #${invoice.invoiceNumber}!`);
  };

  const handleAddChallan = (challan: DeliveryChallan, newItems: DeliveryChallanItem[]) => {
    const challans = [challan, ...data.challans];
    const addedItems = newItems.map((item, idx) => ({ ...item, id: Date.now() + idx, challanId: challan.id }));
    const challanItems = [...addedItems, ...data.challanItems];
    persistAppData({ challans, challanItems });
    refreshData();
  };

  const handleDeleteChallan = (challan: DeliveryChallan) => {
    if (!window.confirm(`Delete delivery challan ${challan.challanNumber}?`)) return;
    const challans = data.challans.filter((c) => c.id !== challan.id);
    const challanItems = data.challanItems.filter((item) => item.challanId !== challan.id);
    persistAppData({ challans, challanItems });
    refreshData();
  };

  const handleConvertChallan = (challan: DeliveryChallan) => {
    const cItems = data.challanItems.filter((item) => item.challanId === challan.id);
    const invoiceId = Date.now();
    const invoice: Invoice = {
      id: invoiceId,
      invoiceNumber: `INV-${Math.floor(1000 + Math.random() * 9000)}`,
      customerId: challan.customerId,
      issueDate: Date.now(),
      dueDate: Date.now() + 86400000 * 7,
      subtotalPaise: 100000, // Default 1000
      taxPaise: 18000,
      discountPaise: 0,
      totalPaise: 118000,
      paidPaise: 0,
      notes: `Created from delivery challan ${challan.challanNumber}`,
      status: 'UNPAID',
      createdAt: Date.now()
    };
    const invItems: InvoiceItem[] = cItems.map((ci, idx) => ({
      id: Date.now() + idx,
      invoiceId,
      description: ci.description,
      quantity: ci.quantity,
      unitPricePaise: 50000,
      lineTotalPaise: Math.round(ci.quantity * 50000),
      productId: null
    }));

    const challans = data.challans.map((c) => (c.id === challan.id ? { ...c, convertedInvoiceId: invoiceId } : c));
    const invoices = [invoice, ...data.invoices];
    const invoiceItems = [...invItems, ...data.invoiceItems];

    persistAppData({ challans, invoices, invoiceItems });
    refreshData();
    alert(`Delivery challan converted to Invoice #${invoice.invoiceNumber}!`);
  };

  const handleSaveProfile = (profile: BusinessProfile) => {
    persistAppData({ businessProfile: profile });
    refreshData();
  };

  // Calculate low stock count
  const lowStockCount = data.products.filter((p) => p.stockQuantity <= p.lowStockThreshold).length;

  // Calculate product sales summary
  const productSales = data.products.map((p) => {
    const totalSold = data.invoiceItems
      .filter((item) => item.productId === p.id)
      .reduce((sum, item) => sum + item.quantity, 0);
    return { productId: p.id, totalSold };
  });

  return (
    <div className="min-h-screen bg-[#080f22] text-slate-100 flex flex-col font-sans">
      <Navbar currentTab={currentTab} setTab={setTab} lowStockCount={lowStockCount} />

      <main className="flex-1 pb-12 bg-[#080f22]">
        {currentTab === 'home' && (
          <Dashboard
            customers={data.customers}
            invoices={data.invoices}
            products={data.products}
            lowStockCount={lowStockCount}
            profile={data.businessProfile}
            setTab={setTab}
            openNewInvoice={() => setTab('invoices')}
            openNewCustomer={() => setTab('customers')}
            openNewProduct={() => setTab('inventory')}
          />
        )}

        {currentTab === 'customers' && (
          <CustomersView
            customers={data.customers}
            invoices={data.invoices}
            onSaveCustomer={handleSaveCustomer}
            onDeleteCustomer={handleDeleteCustomer}
          />
        )}

        {currentTab === 'inventory' && (
          <InventoryView
            products={data.products}
            salesSummary={productSales}
            lowStockCount={lowStockCount}
            onSaveProduct={handleSaveProduct}
            onDeleteProduct={handleDeleteProduct}
          />
        )}

        {currentTab === 'invoices' && (
          <InvoicesView
            invoices={data.invoices}
            invoiceItems={data.invoiceItems}
            customers={data.customers}
            payments={data.payments}
            profile={data.businessProfile}
            onSaveInvoice={handleSaveInvoice}
            onDeleteInvoice={handleDeleteInvoice}
            onRecordPayment={handleRecordPayment}
          />
        )}

        {currentTab === 'operations' && (
          <OperationsView
            suppliers={data.suppliers}
            purchases={data.purchaseInvoices}
            purchaseItems={data.purchaseItems}
            expenses={data.expenses}
            quotations={data.quotations}
            quotationItems={data.quotationItems}
            challans={data.challans}
            challanItems={data.challanItems}
            invoices={data.invoices}
            customers={data.customers}
            products={data.products}
            onAddSupplier={handleAddSupplier}
            onUpdateSupplier={handleAddSupplier}
            onDeleteSupplier={handleDeleteSupplier}
            onAddExpense={handleAddExpense}
            onUpdateExpense={handleAddExpense}
            onDeleteExpense={handleDeleteExpense}
            onAddPurchase={handleAddPurchase}
            onDeletePurchase={handleDeletePurchase}
            onAddQuotation={handleAddQuotation}
            onDeleteQuotation={handleDeleteQuotation}
            onConvertQuotation={handleConvertQuotation}
            onAddChallan={handleAddChallan}
            onDeleteChallan={handleDeleteChallan}
            onConvertChallan={handleConvertChallan}
          />
        )}

        {currentTab === 'assistant' && (
          <AssistantView
            invoices={data.invoices}
            customers={data.customers}
            products={data.products}
            onRemindCustomer={(inv) => alert(`Payment reminder for invoice #${inv.invoiceNumber} triggered!`)}
          />
        )}

        {currentTab === 'business' && (
          <BusinessProfileView
            profile={data.businessProfile}
            onSaveProfile={handleSaveProfile}
          />
        )}

        {currentTab === 'cloud' && (
          <CloudSyncView onRefreshData={refreshData} />
        )}
      </main>
    </div>
  );
}
export default App;
