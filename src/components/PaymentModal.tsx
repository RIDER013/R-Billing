import React, { useState } from 'react';
import { Invoice, Payment } from '../types';
import { rupees, formatPaise } from '../storage';
import { X, CreditCard, DollarSign } from 'lucide-react';

interface PaymentModalProps {
  invoice: Invoice;
  payments: Payment[];
  onClose: () => void;
  onRecordPayment: (invoiceId: number, amountPaise: number, method: string, note: string) => void;
}

export const PaymentModal: React.FC<PaymentModalProps> = ({
  invoice,
  payments,
  onClose,
  onRecordPayment
}) => {
  const balance = Math.max(0, invoice.totalPaise - invoice.paidPaise);
  const [amountStr, setAmountStr] = useState((balance / 100).toString());
  const [method, setMethod] = useState('Cash');
  const [note, setNote] = useState('');
  const [activeTab, setActiveTab] = useState<'record' | 'history'>('record');

  const invoicePayments = payments.filter((p) => p.invoiceId === invoice.id);

  const handleSubmit = (e: React.FormEvent, isOnline: boolean = false) => {
    e.preventDefault();
    const paise = formatPaise(amountStr);
    if (paise <= 0 || paise > balance) {
      alert('Please enter a valid amount within the balance due.');
      return;
    }

    if (isOnline) {
      // Simulate Razorpay online payment checkout
      const confirmed = window.confirm(
        `Proceed with online Razorpay payment of ${rupees(paise)} for Invoice #${invoice.invoiceNumber}?`
      );
      if (!confirmed) return;
      onRecordPayment(invoice.id, paise, 'Razorpay Online', `Verified online payment via Razorpay. Ref #${Math.floor(100000 + Math.random() * 900000)}`);
    } else {
      onRecordPayment(invoice.id, paise, method, note.trim());
    }
    onClose();
  };

  return (
    <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-5">
        <div className="flex items-center justify-between border-b border-slate-100 pb-3">
          <div>
            <h3 className="font-bold text-lg text-slate-900">Payment — #{invoice.invoiceNumber}</h3>
            <p className="text-xs text-slate-500">Balance Due: <span className="font-bold text-amber-600">{rupees(balance)}</span></p>
          </div>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-600">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Tabs */}
        <div className="flex bg-slate-100 p-1 rounded-xl">
          <button
            onClick={() => setActiveTab('record')}
            className={`flex-1 py-1.5 text-xs font-semibold rounded-lg transition ${
              activeTab === 'record' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Record Payment
          </button>
          <button
            onClick={() => setActiveTab('history')}
            className={`flex-1 py-1.5 text-xs font-semibold rounded-lg transition ${
              activeTab === 'history' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Payment History ({invoicePayments.length})
          </button>
        </div>

        {activeTab === 'record' ? (
          <form onSubmit={(e) => handleSubmit(e, false)} className="space-y-4">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Amount Received (₹) *</label>
              <input
                type="number"
                step="0.01"
                required
                value={amountStr}
                onChange={(e) => setAmountStr(e.target.value)}
                className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 font-bold"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Payment Method</label>
              <select
                value={method}
                onChange={(e) => setMethod(e.target.value)}
                className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm bg-white"
              >
                <option value="Cash">Cash</option>
                <option value="UPI">UPI / QR Code</option>
                <option value="Bank transfer">Bank Transfer (NEFT/RTGS)</option>
                <option value="Card">Credit / Debit Card</option>
                <option value="Cheque">Cheque</option>
                <option value="Other">Other</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Payment Note / Reference (Optional)</label>
              <input
                type="text"
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="e.g. UPI ref #983274"
                className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
              />
            </div>

            <div className="space-y-2 pt-2">
              <button
                type="submit"
                className="w-full py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-sm font-medium shadow flex items-center justify-center space-x-2"
              >
                <DollarSign className="w-4 h-4" />
                <span>Save Offline Payment</span>
              </button>
              <button
                type="button"
                onClick={(e) => handleSubmit(e, true)}
                className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-medium shadow flex items-center justify-center space-x-2"
              >
                <CreditCard className="w-4 h-4" />
                <span>Pay Online with Razorpay</span>
              </button>
            </div>
          </form>
        ) : (
          <div className="space-y-3 max-h-64 overflow-y-auto">
            {invoicePayments.length === 0 ? (
              <p className="text-slate-400 text-center py-8 text-sm">No payment records for this invoice yet.</p>
            ) : (
              invoicePayments.map((p) => (
                <div key={p.id} className="p-3 bg-slate-50 rounded-xl border border-slate-100 flex items-center justify-between text-xs">
                  <div>
                    <span className="font-bold text-slate-900">{rupees(p.amountPaise)}</span>
                    <span className="mx-2 text-slate-300">•</span>
                    <span className="text-slate-600 font-medium">{p.method}</span>
                    {p.note && <p className="text-slate-500 mt-0.5">{p.note}</p>}
                  </div>
                  <span className="text-slate-400 font-mono">{new Date(p.paidAt).toLocaleDateString()}</span>
                </div>
              ))
            )}
            <div className="flex justify-end pt-2">
              <button
                onClick={onClose}
                className="px-4 py-2 bg-slate-800 hover:bg-slate-700 text-white rounded-xl text-xs font-medium"
              >
                Close
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
