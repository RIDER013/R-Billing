import React from 'react';
import { Invoice, InvoiceItem, Customer, BusinessProfile } from '../types';
import { rupees } from '../storage';
import { Printer, X, Share2, CheckCircle } from 'lucide-react';

interface InvoicePdfModalProps {
  invoice: Invoice;
  items: InvoiceItem[];
  customer?: Customer;
  profile: BusinessProfile;
  onClose: () => void;
}

export const InvoicePdfModal: React.FC<InvoicePdfModalProps> = ({
  invoice,
  items,
  customer,
  profile,
  onClose
}) => {
  const balance = Math.max(0, invoice.totalPaise - invoice.paidPaise);

  const handlePrint = () => {
    window.print();
  };

  const handleShare = () => {
    const text = `Invoice #${invoice.invoiceNumber}\nDate: ${new Date(invoice.issueDate).toLocaleDateString()}\nTotal: ${rupees(invoice.totalPaise)}\nPaid: ${rupees(invoice.paidPaise)}\nBalance: ${rupees(balance)}\nStatus: ${invoice.status}\nThank you for your business!`;
    if (navigator.share) {
      navigator.share({ title: `Invoice #${invoice.invoiceNumber}`, text }).catch(() => {});
    } else {
      navigator.clipboard.writeText(text);
      alert('Invoice details copied to clipboard!');
    }
  };

  return (
    <div className="fixed inset-0 bg-slate-900/60 backdrop-blur-sm z-50 flex items-center justify-center p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl max-w-2xl w-full p-8 shadow-2xl space-y-6 my-8 print:shadow-none print:m-0 print:p-0">
        {/* Actions bar (hidden when printing) */}
        <div className="flex items-center justify-between border-b border-slate-100 pb-4 print:hidden">
          <div className="flex items-center space-x-2">
            <span className="font-bold text-lg text-slate-900">Tax Invoice Preview</span>
            <span className={`text-xs px-2 py-0.5 rounded font-semibold ${
              invoice.status === 'PAID' ? 'bg-emerald-100 text-emerald-800' :
              invoice.status === 'PARTIAL' ? 'bg-amber-100 text-amber-800' : 'bg-rose-100 text-rose-800'
            }`}>
              {invoice.status}
            </span>
          </div>
          <div className="flex items-center space-x-2">
            <button
              onClick={handleShare}
              className="px-3 py-2 border border-slate-200 text-slate-700 rounded-xl text-xs font-medium flex items-center space-x-1.5 hover:bg-slate-50"
            >
              <Share2 className="w-3.5 h-3.5" />
              <span>Share</span>
            </button>
            <button
              onClick={handlePrint}
              className="px-3 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-medium flex items-center space-x-1.5 shadow"
            >
              <Printer className="w-3.5 h-3.5" />
              <span>Print / PDF</span>
            </button>
            <button onClick={onClose} className="text-slate-400 hover:text-slate-600 pl-2">
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Invoice Printable Document Layout */}
        <div className="space-y-6 text-slate-800 bg-white p-6 rounded-xl border border-slate-100 print:border-none print:p-0">
          {/* Header */}
          <div className="flex justify-between items-start border-b border-slate-200 pb-6">
            <div>
              <h1 className="text-2xl font-black text-blue-600 tracking-tight">{profile.name}</h1>
              <p className="text-xs text-slate-500 mt-1 whitespace-pre-line">{profile.address}</p>
              <p className="text-xs text-slate-500 mt-0.5">Phone: {profile.phone}</p>
              <p className="text-xs font-mono text-slate-600 mt-0.5">GSTIN: {profile.gstin}</p>
            </div>
            <div className="text-right">
              <h2 className="text-xl font-bold text-slate-900">TAX INVOICE</h2>
              <p className="text-sm font-bold text-blue-600 mt-1">{invoice.invoiceNumber}</p>
              <p className="text-xs text-slate-500 mt-1">Date: {new Date(invoice.issueDate).toLocaleDateString()}</p>
              {invoice.dueDate && (
                <p className="text-xs text-slate-500">Due Date: {new Date(invoice.dueDate).toLocaleDateString()}</p>
              )}
            </div>
          </div>

          {/* Customer Bill To */}
          <div className="bg-slate-50 p-4 rounded-xl border border-slate-100">
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-1">Billed To:</h3>
            <p className="font-bold text-slate-900">{customer ? customer.name : 'Walk-in Customer'}</p>
            {customer && (
              <>
                {customer.address && <p className="text-xs text-slate-600 mt-0.5">{customer.address}</p>}
                {customer.phone && <p className="text-xs text-slate-600 mt-0.5">Phone: {customer.phone}</p>}
                {customer.taxNumber && <p className="text-xs font-mono text-slate-600 mt-0.5">GSTIN: {customer.taxNumber}</p>}
              </>
            )}
          </div>

          {/* Items Table */}
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-slate-500 text-xs uppercase tracking-wider">
                <th className="py-2.5 font-semibold">Description</th>
                <th className="py-2.5 font-semibold text-center">Qty</th>
                <th className="py-2.5 font-semibold text-right">Unit Price</th>
                <th className="py-2.5 font-semibold text-right">Amount</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 text-xs">
              {items.map((item, idx) => (
                <tr key={idx}>
                  <td className="py-3 font-medium text-slate-900">{item.description}</td>
                  <td className="py-3 text-center">{item.quantity}</td>
                  <td className="py-3 text-right">{rupees(item.unitPricePaise)}</td>
                  <td className="py-3 text-right font-medium">{rupees(item.lineTotalPaise)}</td>
                </tr>
              ))}
            </tbody>
          </table>

          {/* Totals Summary */}
          <div className="flex justify-end pt-4 border-t border-slate-200">
            <div className="w-64 space-y-1.5 text-xs">
              <div className="flex justify-between">
                <span className="text-slate-500">Subtotal:</span>
                <span className="font-medium">{rupees(invoice.subtotalPaise)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Tax / GST:</span>
                <span className="font-medium">{rupees(invoice.taxPaise)}</span>
              </div>
              {invoice.discountPaise > 0 && (
                <div className="flex justify-between text-rose-600">
                  <span>Discount:</span>
                  <span>-{rupees(invoice.discountPaise)}</span>
                </div>
              )}
              <div className="flex justify-between pt-2 border-t border-slate-200 text-sm font-bold text-slate-900">
                <span>Grand Total:</span>
                <span>{rupees(invoice.totalPaise)}</span>
              </div>
              <div className="flex justify-between text-emerald-600 font-semibold">
                <span>Amount Paid:</span>
                <span>{rupees(invoice.paidPaise)}</span>
              </div>
              <div className="flex justify-between text-amber-600 font-bold pt-1">
                <span>Balance Due:</span>
                <span>{rupees(balance)}</span>
              </div>
            </div>
          </div>

          {/* Notes & Footer */}
          {invoice.notes && (
            <div className="pt-4 border-t border-slate-100 text-xs text-slate-600">
              <span className="font-bold text-slate-700">Notes: </span>
              {invoice.notes}
            </div>
          )}

          <div className="pt-6 text-center text-xs text-slate-400 border-t border-slate-100">
            <p>Authorized Signatory • Computer Generated Invoice</p>
          </div>
        </div>

        {/* Close button for print/modal */}
        <div className="flex justify-end pt-2 print:hidden">
          <button
            onClick={onClose}
            className="px-5 py-2 bg-slate-800 hover:bg-slate-700 text-white rounded-xl text-sm font-medium"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
};
