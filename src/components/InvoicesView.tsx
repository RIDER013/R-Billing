import React, { useState } from 'react';
import { Invoice, InvoiceItem, Customer, Payment } from '../types';
import { rupees } from '../storage';
import { FilePlus, Search, FileText, Printer, DollarSign, Copy, Trash2, Bell } from 'lucide-react';
import { InvoiceEditorModal } from './InvoiceEditorModal';
import { InvoicePdfModal } from './InvoicePdfModal';
import { PaymentModal } from './PaymentModal';

interface InvoicesViewProps {
  invoices: Invoice[];
  invoiceItems: InvoiceItem[];
  customers: Customer[];
  payments: Payment[];
  profile: any;
  onSaveInvoice: (invoice: Invoice, items: InvoiceItem[]) => void;
  onDeleteInvoice: (invoiceId: number) => void;
  onRecordPayment: (invoiceId: number, amountPaise: number, method: string, note: string) => void;
}

export const InvoicesView: React.FC<InvoicesViewProps> = ({
  invoices,
  invoiceItems,
  customers,
  payments,
  profile,
  onSaveInvoice,
  onDeleteInvoice,
  onRecordPayment
}) => {
  const [query, setQuery] = useState('');
  const [isEditorOpen, setIsEditorOpen] = useState(false);
  const [editingInvoice, setEditingInvoice] = useState<Invoice | null>(null);
  const [editingItems, setEditingItems] = useState<InvoiceItem[]>([]);

  const [pdfInvoice, setPdfInvoice] = useState<Invoice | null>(null);
  const [paymentInvoice, setPaymentInvoice] = useState<Invoice | null>(null);

  const openCreateModal = () => {
    setEditingInvoice(null);
    setEditingItems([]);
    setIsEditorOpen(true);
  };

  const openEditModal = (inv: Invoice) => {
    const items = invoiceItems.filter((item) => item.invoiceId === inv.id);
    setEditingInvoice(inv);
    setEditingItems(items);
    setIsEditorOpen(true);
  };

  const openDuplicateModal = (inv: Invoice) => {
    const items = invoiceItems
      .filter((item) => item.invoiceId === inv.id)
      .map((item) => ({ ...item, id: 0, invoiceId: 0 }));
    const duplicated: Invoice = {
      ...inv,
      id: 0,
      invoiceNumber: `INV-${Math.floor(1000 + Math.random() * 9000)}`,
      issueDate: Date.now(),
      paidPaise: 0,
      status: 'UNPAID'
    };
    setEditingInvoice(duplicated);
    setEditingItems(items);
    setIsEditorOpen(true);
  };

  const handleRemind = (inv: Invoice) => {
    const customer = customers.find((c) => c.id === inv.customerId);
    const balance = Math.max(0, inv.totalPaise - inv.paidPaise);
    const text = `Payment Reminder: Invoice #${inv.invoiceNumber} for ${rupees(balance)} is pending. Please make the payment at your earliest convenience. Thank you!`;
    if (navigator.share) {
      navigator.share({ title: `Payment Reminder #${inv.invoiceNumber}`, text }).catch(() => {});
    } else {
      navigator.clipboard.writeText(text);
      alert(`Reminder text for ${customer?.name || 'Customer'} copied to clipboard!`);
    }
  };

  const filteredInvoices = invoices.filter((inv) => {
    const customer = customers.find((c) => c.id === inv.customerId);
    const customerName = customer ? customer.name : '';
    return (
      inv.invoiceNumber.toLowerCase().includes(query.toLowerCase()) ||
      customerName.toLowerCase().includes(query.toLowerCase())
    );
  });

  return (
    <div className="max-w-7xl mx-auto px-4 py-6 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Invoices & Billing</h2>
          <p className="text-sm text-slate-500">Create tax invoices, track payments, print PDF and send reminders</p>
        </div>
        <button
          onClick={openCreateModal}
          className="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2.5 rounded-xl font-medium text-sm flex items-center space-x-2 shadow transition"
        >
          <FilePlus className="w-4 h-4" />
          <span>New Invoice</span>
        </button>
      </div>

      {/* Search Bar */}
      <div className="bg-white p-4 rounded-xl shadow-sm border border-slate-100 flex items-center space-x-3">
        <Search className="w-5 h-5 text-slate-400" />
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search by invoice number or customer name..."
          className="w-full bg-transparent border-none outline-none text-slate-900 placeholder:text-slate-400 text-sm"
        />
      </div>

      {/* Invoices List */}
      <div className="space-y-3">
        {filteredInvoices.length === 0 ? (
          <div className="bg-white rounded-xl p-12 text-center text-slate-400 border border-slate-100">
            No invoices found.
          </div>
        ) : (
          filteredInvoices.map((inv) => {
            const customer = customers.find((c) => c.id === inv.customerId);
            const balance = Math.max(0, inv.totalPaise - inv.paidPaise);

            return (
              <div key={inv.id} className="bg-white rounded-xl p-5 shadow-sm border border-slate-100 flex flex-col md:flex-row md:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center space-x-3">
                    <span className="font-bold text-lg text-slate-900">{inv.invoiceNumber}</span>
                    <span className={`text-xs px-2.5 py-0.5 rounded-full font-semibold ${
                      inv.status === 'PAID' ? 'bg-emerald-100 text-emerald-800' :
                      inv.status === 'PARTIAL' ? 'bg-amber-100 text-amber-800' : 'bg-rose-100 text-rose-800'
                    }`}>
                      {inv.status}
                    </span>
                  </div>
                  <p className="text-sm font-medium text-slate-700">{customer ? customer.name : 'Walk-in Customer'}</p>
                  <p className="text-xs text-slate-400">
                    Issued: {new Date(inv.issueDate).toLocaleDateString()} {inv.dueDate ? `• Due: ${new Date(inv.dueDate).toLocaleDateString()}` : ''}
                  </p>
                </div>

                <div className="flex flex-col md:items-end">
                  <div className="text-lg font-bold text-slate-900">{rupees(inv.totalPaise)}</div>
                  <div className="text-xs text-slate-500">
                    Paid: <span className="font-medium text-emerald-600">{rupees(inv.paidPaise)}</span> • Balance: <span className="font-medium text-amber-600">{rupees(balance)}</span>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-1.5 pt-2 md:pt-0 border-t md:border-t-0 border-slate-100">
                  <button
                    onClick={() => setPdfInvoice(inv)}
                    className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-lg text-xs font-medium flex items-center space-x-1"
                    title="Print / View PDF"
                  >
                    <Printer className="w-3.5 h-3.5" />
                    <span>PDF</span>
                  </button>
                  <button
                    onClick={() => setPaymentInvoice(inv)}
                    className="px-3 py-1.5 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 rounded-lg text-xs font-medium flex items-center space-x-1"
                    title="Record Payment"
                  >
                    <DollarSign className="w-3.5 h-3.5" />
                    <span>Payment</span>
                  </button>
                  <button
                    onClick={() => handleRemind(inv)}
                    className="px-3 py-1.5 bg-blue-50 hover:bg-blue-100 text-blue-700 rounded-lg text-xs font-medium flex items-center space-x-1"
                    title="Send Payment Reminder"
                  >
                    <Bell className="w-3.5 h-3.5" />
                    <span>Remind</span>
                  </button>
                  <button
                    onClick={() => openDuplicateModal(inv)}
                    className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-lg text-xs font-medium flex items-center space-x-1"
                    title="Duplicate Invoice"
                  >
                    <Copy className="w-3.5 h-3.5" />
                    <span>Copy</span>
                  </button>
                  <button
                    onClick={() => openEditModal(inv)}
                    className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-lg text-xs font-medium"
                  >
                    Edit
                  </button>
                  <button
                    onClick={() => {
                      if (window.confirm(`Delete invoice #${inv.invoiceNumber}?`)) {
                        onDeleteInvoice(inv.id);
                      }
                    }}
                    className="p-1.5 text-slate-400 hover:text-rose-600 rounded-lg hover:bg-rose-50"
                    title="Delete Invoice"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Invoice Editor Modal */}
      {isEditorOpen && (
        <InvoiceEditorModal
          customers={customers}
          products={[]} // We can pass products if imported from app state
          existingInvoice={editingInvoice}
          existingItems={editingItems}
          onCancel={() => setIsEditorOpen(false)}
          onSave={(invoice, items) => {
            onSaveInvoice(invoice, items);
            setIsEditorOpen(false);
          }}
        />
      )}

      {/* PDF / Print Preview Modal */}
      {pdfInvoice && (
        <InvoicePdfModal
          invoice={pdfInvoice}
          items={invoiceItems.filter((item) => item.invoiceId === pdfInvoice.id)}
          customer={customers.find((c) => c.id === pdfInvoice.customerId)}
          profile={profile}
          onClose={() => setPdfInvoice(null)}
        />
      )}

      {/* Payment Modal */}
      {paymentInvoice && (
        <PaymentModal
          invoice={paymentInvoice}
          payments={payments}
          onClose={() => setPaymentInvoice(null)}
          onRecordPayment={onRecordPayment}
        />
      )}
    </div>
  );
};
