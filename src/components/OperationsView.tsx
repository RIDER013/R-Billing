import React, { useState } from 'react';
import {
  Supplier,
  PurchaseInvoice,
  PurchaseItem,
  Expense,
  Quotation,
  QuotationItem,
  DeliveryChallan,
  DeliveryChallanItem,
  Invoice,
  Customer,
  Product
} from '../types';
import { rupees, parseDate, formatDate } from '../storage';
import { Briefcase, Users, ShoppingCart, TrendingDown, FileText, Truck, BarChart3, Plus, Trash2, Edit3, Share2, ArrowRight } from 'lucide-react';

interface OperationsViewProps {
  suppliers: Supplier[];
  purchases: PurchaseInvoice[];
  purchaseItems: PurchaseItem[];
  expenses: Expense[];
  quotations: Quotation[];
  quotationItems: QuotationItem[];
  challans: DeliveryChallan[];
  challanItems: DeliveryChallanItem[];
  invoices: Invoice[];
  customers: Customer[];
  products: Product[];

  onAddSupplier: (supplier: Supplier) => void;
  onUpdateSupplier: (supplier: Supplier) => void;
  onDeleteSupplier: (supplier: Supplier) => void;

  onAddExpense: (expense: Expense) => void;
  onUpdateExpense: (expense: Expense) => void;
  onDeleteExpense: (expense: Expense) => void;

  onAddPurchase: (purchase: PurchaseInvoice, items: PurchaseItem[]) => void;
  onDeletePurchase: (purchase: PurchaseInvoice) => void;

  onAddQuotation: (quotation: Quotation, items: QuotationItem[]) => void;
  onDeleteQuotation: (quotation: Quotation) => void;
  onConvertQuotation: (quotation: Quotation) => void;

  onAddChallan: (challan: DeliveryChallan, items: DeliveryChallanItem[]) => void;
  onDeleteChallan: (challan: DeliveryChallan) => void;
  onConvertChallan: (challan: DeliveryChallan) => void;
}

export const OperationsView: React.FC<OperationsViewProps> = ({
  suppliers,
  purchases,
  purchaseItems,
  expenses,
  quotations,
  quotationItems,
  challans,
  challanItems,
  invoices,
  customers,
  products,
  onAddSupplier,
  onUpdateSupplier,
  onDeleteSupplier,
  onAddExpense,
  onUpdateExpense,
  onDeleteExpense,
  onAddPurchase,
  onDeletePurchase,
  onAddQuotation,
  onDeleteQuotation,
  onConvertQuotation,
  onAddChallan,
  onDeleteChallan,
  onConvertChallan
}) => {
  const [subTab, setSubTab] = useState<'suppliers' | 'purchases' | 'expenses' | 'quotations' | 'challans' | 'reports'>('suppliers');

  // Supplier form state
  const [supplierName, setSupplierName] = useState('');
  const [supplierPhone, setSupplierPhone] = useState('');
  const [supplierEmail, setSupplierEmail] = useState('');
  const [supplierAddress, setSupplierAddress] = useState('');
  const [supplierGstin, setSupplierGstin] = useState('');

  // Expense form state
  const [expenseTitle, setExpenseTitle] = useState('');
  const [expenseCategory, setExpenseCategory] = useState('Utilities');
  const [expenseAmount, setExpenseAmount] = useState('');
  const [expenseDate, setExpenseDate] = useState(formatDate(Date.now()));
  const [expenseMethod, setExpenseMethod] = useState('Cash');
  const [expenseNote, setExpenseNote] = useState('');

  // Report date range
  const [reportFrom, setReportFrom] = useState('');
  const [reportTo, setReportTo] = useState('');

  const handleSaveSupplier = (e: React.FormEvent) => {
    e.preventDefault();
    if (!supplierName.trim()) return;
    onAddSupplier({
      id: Date.now(),
      name: supplierName.trim(),
      phone: supplierPhone.trim(),
      email: supplierEmail.trim(),
      address: supplierAddress.trim(),
      gstin: supplierGstin.trim(),
      createdAt: Date.now()
    });
    setSupplierName('');
    setSupplierPhone('');
    setSupplierEmail('');
    setSupplierAddress('');
    setSupplierGstin('');
  };

  const handleSaveExpense = (e: React.FormEvent) => {
    e.preventDefault();
    const amount = Math.round((parseFloat(expenseAmount) || 0) * 100);
    if (!expenseTitle.trim() || amount <= 0) return;
    onAddExpense({
      id: Date.now(),
      title: expenseTitle.trim(),
      category: expenseCategory.trim(),
      amountPaise: amount,
      expenseDate: parseDate(expenseDate),
      paymentMethod: expenseMethod,
      note: expenseNote.trim()
    });
    setExpenseTitle('');
    setExpenseAmount('');
    setExpenseNote('');
  };

  const shareText = (title: string, body: string) => {
    if (navigator.share) {
      navigator.share({ title, text: body }).catch(() => {});
    } else {
      navigator.clipboard.writeText(body);
      alert(`${title} copied to clipboard!`);
    }
  };

  // Report calculations
  const fromMillis = reportFrom ? parseDate(reportFrom) : null;
  const toMillis = reportTo ? parseDate(reportTo) + 86400000 : null;

  const filteredInvoices = invoices.filter(
    (inv) => (!fromMillis || inv.issueDate >= fromMillis) && (!toMillis || inv.issueDate < toMillis)
  );
  const filteredPurchases = purchases.filter(
    (p) => (!fromMillis || p.purchaseDate >= fromMillis) && (!toMillis || p.purchaseDate < toMillis)
  );
  const filteredExpenses = expenses.filter(
    (e) => (!fromMillis || e.expenseDate >= fromMillis) && (!toMillis || e.expenseDate < toMillis)
  );

  const salesTotal = filteredInvoices.reduce((sum, inv) => sum + inv.totalPaise, 0);
  const salesTax = filteredInvoices.reduce((sum, inv) => sum + inv.taxPaise, 0);
  const receivedTotal = filteredInvoices.reduce((sum, inv) => sum + inv.paidPaise, 0);
  const purchaseTotal = filteredPurchases.reduce((sum, p) => sum + p.totalPaise, 0);
  const purchaseTax = filteredPurchases.reduce((sum, p) => sum + p.taxPaise, 0);
  const expenseTotal = filteredExpenses.reduce((sum, e) => sum + e.amountPaise, 0);

  return (
    <div className="max-w-7xl mx-auto px-4 py-6 space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-slate-900">Business Operations</h2>
        <p className="text-sm text-slate-500">Manage suppliers, purchase invoices, expenses, quotations, delivery challans & reports</p>
      </div>

      {/* Sub Tabs */}
      <div className="flex bg-white p-1.5 rounded-xl shadow-sm border border-slate-100 overflow-x-auto space-x-1">
        {[
          { id: 'suppliers', label: 'Suppliers', icon: Users },
          { id: 'purchases', label: 'Purchases', icon: ShoppingCart },
          { id: 'expenses', label: 'Expenses', icon: TrendingDown },
          { id: 'quotations', label: 'Quotations', icon: FileText },
          { id: 'challans', label: 'Delivery Challans', icon: Truck },
          { id: 'reports', label: 'GST & Reports', icon: BarChart3 }
        ].map((tab) => {
          const Icon = tab.icon;
          const isActive = subTab === tab.id;
          return (
            <button
              key={tab.id}
              onClick={() => setSubTab(tab.id as any)}
              className={`flex items-center space-x-2 px-4 py-2.5 rounded-lg text-xs font-semibold whitespace-nowrap transition ${
                isActive ? 'bg-blue-600 text-white shadow' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
              }`}
            >
              <Icon className="w-4 h-4" />
              <span>{tab.label}</span>
            </button>
          );
        })}
      </div>

      {/* Suppliers Tab */}
      {subTab === 'suppliers' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-4">
            <h3 className="font-bold text-lg text-slate-900">Add Supplier</h3>
            <form onSubmit={handleSaveSupplier} className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Supplier Name *</label>
                <input
                  type="text"
                  required
                  value={supplierName}
                  onChange={(e) => setSupplierName(e.target.value)}
                  placeholder="e.g. Global Spares Hub"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Phone</label>
                <input
                  type="text"
                  value={supplierPhone}
                  onChange={(e) => setSupplierPhone(e.target.value)}
                  placeholder="9900112233"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Email</label>
                <input
                  type="email"
                  value={supplierEmail}
                  onChange={(e) => setSupplierEmail(e.target.value)}
                  placeholder="supplier@example.com"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Address</label>
                <textarea
                  value={supplierAddress}
                  onChange={(e) => setSupplierAddress(e.target.value)}
                  rows={2}
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm resize-none"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">GSTIN</label>
                <input
                  type="text"
                  value={supplierGstin}
                  onChange={(e) => setSupplierGstin(e.target.value)}
                  placeholder="29DDDDD4444D1Z8"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm uppercase font-mono"
                />
              </div>
              <button
                type="submit"
                className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-medium shadow"
              >
                Save Supplier
              </button>
            </form>
          </div>

          <div className="lg:col-span-2 bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-4">
            <h3 className="font-bold text-lg text-slate-900">Suppliers List ({suppliers.length})</h3>
            <div className="space-y-3">
              {suppliers.length === 0 ? (
                <p className="text-slate-400 text-center py-8 text-sm">No suppliers registered yet.</p>
              ) : (
                suppliers.map((s) => (
                  <div key={s.id} className="p-4 rounded-xl bg-slate-50 border border-slate-100 flex items-center justify-between">
                    <div>
                      <h4 className="font-bold text-slate-900">{s.name}</h4>
                      <p className="text-xs text-slate-500 mt-0.5">{s.phone} • GSTIN: {s.gstin || 'N/A'}</p>
                      {s.address && <p className="text-xs text-slate-400 mt-0.5">{s.address}</p>}
                    </div>
                    <button
                      onClick={() => onDeleteSupplier(s)}
                      className="p-2 text-slate-400 hover:text-rose-600 rounded-lg hover:bg-rose-50"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      {/* Expenses Tab */}
      {subTab === 'expenses' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-4">
            <h3 className="font-bold text-lg text-slate-900">Record Expense</h3>
            <form onSubmit={handleSaveExpense} className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Expense Title *</label>
                <input
                  type="text"
                  required
                  value={expenseTitle}
                  onChange={(e) => setExpenseTitle(e.target.value)}
                  placeholder="e.g. Shop Electricity Bill"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Category</label>
                <input
                  type="text"
                  value={expenseCategory}
                  onChange={(e) => setExpenseCategory(e.target.value)}
                  placeholder="Utilities, Rent, Salary"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Amount (₹) *</label>
                <input
                  type="number"
                  step="0.01"
                  required
                  value={expenseAmount}
                  onChange={(e) => setExpenseAmount(e.target.value)}
                  placeholder="3450.00"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm font-bold"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Date</label>
                <input
                  type="date"
                  value={expenseDate}
                  onChange={(e) => setExpenseDate(e.target.value)}
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Payment Method</label>
                <select
                  value={expenseMethod}
                  onChange={(e) => setExpenseMethod(e.target.value)}
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm bg-white"
                >
                  <option value="Cash">Cash</option>
                  <option value="Bank transfer">Bank Transfer</option>
                  <option value="UPI">UPI</option>
                  <option value="Card">Card</option>
                </select>
              </div>
              <button
                type="submit"
                className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-medium shadow"
              >
                Save Expense
              </button>
            </form>
          </div>

          <div className="lg:col-span-2 bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="font-bold text-lg text-slate-900">Expenses List</h3>
              <span className="text-sm font-bold text-rose-600">
                Total: {rupees(expenses.reduce((sum, e) => sum + e.amountPaise, 0))}
              </span>
            </div>
            <div className="space-y-3">
              {expenses.length === 0 ? (
                <p className="text-slate-400 text-center py-8 text-sm">No expenses recorded yet.</p>
              ) : (
                expenses.map((e) => (
                  <div key={e.id} className="p-4 rounded-xl bg-slate-50 border border-slate-100 flex items-center justify-between">
                    <div>
                      <div className="flex items-center space-x-2">
                        <h4 className="font-bold text-slate-900">{e.title}</h4>
                        <span className="text-xs bg-slate-200 text-slate-700 px-2 py-0.5 rounded">{e.category}</span>
                      </div>
                      <p className="text-xs text-slate-500 mt-1">
                        {new Date(e.expenseDate).toLocaleDateString()} • {e.paymentMethod} {e.note ? `• ${e.note}` : ''}
                      </p>
                    </div>
                    <div className="text-right flex items-center space-x-3">
                      <span className="font-bold text-rose-600">{rupees(e.amountPaise)}</span>
                      <button
                        onClick={() => onDeleteExpense(e)}
                        className="p-1.5 text-slate-400 hover:text-rose-600 rounded"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      {/* Purchases, Quotations, Challans & Reports Placeholders/Lists */}
      {subTab === 'purchases' && (
        <div className="bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="font-bold text-lg text-slate-900">Purchase Invoices ({purchases.length})</h3>
          </div>
          {purchases.length === 0 ? (
            <p className="text-slate-400 text-center py-12 text-sm">No purchase invoices recorded.</p>
          ) : (
            <div className="space-y-3">
              {purchases.map((p) => {
                const supplier = suppliers.find((s) => s.id === p.supplierId);
                return (
                  <div key={p.id} className="p-4 rounded-xl bg-slate-50 border border-slate-100 flex items-center justify-between">
                    <div>
                      <h4 className="font-bold text-slate-900">{p.purchaseNumber}</h4>
                      <p className="text-xs text-slate-500">Supplier: {supplier?.name || 'No supplier'} • Total: {rupees(p.totalPaise)}</p>
                    </div>
                    <div className="flex items-center space-x-2">
                      <button
                        onClick={() => shareText(`Purchase ${p.purchaseNumber}`, `Purchase: ${p.purchaseNumber}\nTotal: ${rupees(p.totalPaise)}`)}
                        className="p-2 text-slate-500 hover:text-blue-600 rounded"
                      >
                        <Share2 className="w-4 h-4" />
                      </button>
                      <button
                        onClick={() => onDeletePurchase(p)}
                        className="p-2 text-slate-400 hover:text-rose-600 rounded"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {subTab === 'quotations' && (
        <div className="bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="font-bold text-lg text-slate-900">Quotations ({quotations.length})</h3>
          </div>
          {quotations.length === 0 ? (
            <p className="text-slate-400 text-center py-12 text-sm">No quotations created.</p>
          ) : (
            <div className="space-y-3">
              {quotations.map((q) => {
                const customer = customers.find((c) => c.id === q.customerId);
                return (
                  <div key={q.id} className="p-4 rounded-xl bg-slate-50 border border-slate-100 flex items-center justify-between">
                    <div>
                      <h4 className="font-bold text-slate-900">{q.quotationNumber}</h4>
                      <p className="text-xs text-slate-500">Customer: {customer?.name || 'Customer'} • Total: {rupees(q.totalPaise)}</p>
                    </div>
                    <div className="flex items-center space-x-2">
                      {q.convertedInvoiceId ? (
                        <span className="text-xs text-emerald-600 font-semibold">Converted to Invoice #{q.convertedInvoiceId}</span>
                      ) : (
                        <button
                          onClick={() => onConvertQuotation(q)}
                          className="px-3 py-1.5 bg-blue-600 text-white rounded-lg text-xs font-medium flex items-center space-x-1"
                        >
                          <span>Convert to Invoice</span>
                          <ArrowRight className="w-3.5 h-3.5" />
                        </button>
                      )}
                      <button
                        onClick={() => onDeleteQuotation(q)}
                        className="p-2 text-slate-400 hover:text-rose-600 rounded"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {subTab === 'challans' && (
        <div className="bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="font-bold text-lg text-slate-900">Delivery Challans ({challans.length})</h3>
          </div>
          {challans.length === 0 ? (
            <p className="text-slate-400 text-center py-12 text-sm">No delivery challans recorded.</p>
          ) : (
            <div className="space-y-3">
              {challans.map((c) => {
                const customer = customers.find((cus) => cus.id === c.customerId);
                return (
                  <div key={c.id} className="p-4 rounded-xl bg-slate-50 border border-slate-100 flex items-center justify-between">
                    <div>
                      <h4 className="font-bold text-slate-900">{c.challanNumber}</h4>
                      <p className="text-xs text-slate-500">Customer: {customer?.name || 'Customer'} {c.reference ? `• Ref: ${c.reference}` : ''}</p>
                    </div>
                    <div className="flex items-center space-x-2">
                      {c.convertedInvoiceId ? (
                        <span className="text-xs text-emerald-600 font-semibold">Invoiced</span>
                      ) : (
                        <button
                          onClick={() => onConvertChallan(c)}
                          className="px-3 py-1.5 bg-blue-600 text-white rounded-lg text-xs font-medium"
                        >
                          Create Invoice
                        </button>
                      )}
                      <button
                        onClick={() => onDeleteChallan(c)}
                        className="p-2 text-slate-400 hover:text-rose-600 rounded"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {subTab === 'reports' && (
        <div className="bg-white rounded-xl p-6 shadow-sm border border-slate-100 space-y-6">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <h3 className="font-bold text-lg text-slate-900">GST & Business Summary Report</h3>
              <p className="text-xs text-slate-500">Sales, purchases, expenses and tax differences</p>
            </div>
            <div className="flex items-center space-x-2">
              <input
                type="date"
                value={reportFrom}
                onChange={(e) => setReportFrom(e.target.value)}
                className="px-3 py-2 border border-slate-200 rounded-xl text-xs"
              />
              <span className="text-xs text-slate-400">to</span>
              <input
                type="date"
                value={reportTo}
                onChange={(e) => setReportTo(e.target.value)}
                className="px-3 py-2 border border-slate-200 rounded-xl text-xs"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="p-4 bg-blue-50 rounded-xl border border-blue-100">
              <p className="text-xs text-blue-600 font-medium">Sales Total</p>
              <h4 className="text-xl font-bold text-slate-900 mt-1">{rupees(salesTotal)}</h4>
              <p className="text-xs text-slate-500 mt-1">{filteredInvoices.length} invoices</p>
            </div>
            <div className="p-4 bg-emerald-50 rounded-xl border border-emerald-100">
              <p className="text-xs text-emerald-600 font-medium">Collections Received</p>
              <h4 className="text-xl font-bold text-slate-900 mt-1">{rupees(receivedTotal)}</h4>
              <p className="text-xs text-slate-500 mt-1">Outstanding: {rupees(salesTotal - receivedTotal)}</p>
            </div>
            <div className="p-4 bg-amber-50 rounded-xl border border-amber-100">
              <p className="text-xs text-amber-600 font-medium">Purchases Total</p>
              <h4 className="text-xl font-bold text-slate-900 mt-1">{rupees(purchaseTotal)}</h4>
              <p className="text-xs text-slate-500 mt-1">{filteredPurchases.length} purchases</p>
            </div>
            <div className="p-4 bg-rose-50 rounded-xl border border-rose-100">
              <p className="text-xs text-rose-600 font-medium">Expenses Total</p>
              <h4 className="text-xl font-bold text-slate-900 mt-1">{rupees(expenseTotal)}</h4>
              <p className="text-xs text-slate-500 mt-1">{filteredExpenses.length} expenses</p>
            </div>
          </div>

          <div className="border-t border-slate-100 pt-4 space-y-2 text-sm">
            <div className="flex justify-between py-2 border-b border-slate-50">
              <span className="text-slate-600">Sales GST Collected:</span>
              <span className="font-bold text-slate-900">{rupees(salesTax)}</span>
            </div>
            <div className="flex justify-between py-2 border-b border-slate-50">
              <span className="text-slate-600">Purchase GST Paid:</span>
              <span className="font-bold text-slate-900">{rupees(purchaseTax)}</span>
            </div>
            <div className="flex justify-between py-2 font-bold text-blue-600">
              <span>GST Liability Difference (Sales − Purchases):</span>
              <span>{rupees(salesTax - purchaseTax)}</span>
            </div>
          </div>

          <div className="flex justify-end pt-2">
            <button
              onClick={() =>
                shareText(
                  'Business Summary Report',
                  `R-Billing Summary Report\nSales Total: ${rupees(salesTotal)}\nReceived: ${rupees(receivedTotal)}\nPurchases: ${rupees(purchaseTotal)}\nExpenses: ${rupees(expenseTotal)}`
                )
              }
              className="px-4 py-2 bg-slate-900 text-white rounded-xl text-xs font-medium flex items-center space-x-2"
            >
              <Share2 className="w-4 h-4" />
              <span>Share Report</span>
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
