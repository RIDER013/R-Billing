import React, { useState } from 'react';
import { Customer, Product, Invoice, InvoiceItem } from '../types';
import { rupees } from '../storage';
import { Plus, Trash2, X, FileText } from 'lucide-react';

interface InvoiceEditorModalProps {
  customers: Customer[];
  products: Product[];
  existingInvoice?: Invoice | null;
  existingItems?: InvoiceItem[];
  onCancel: () => void;
  onSave: (invoice: Invoice, items: InvoiceItem[]) => void;
}

interface DraftLine {
  id: string;
  description: string;
  quantity: string;
  unitPrice: string;
  productId: number | null;
}

export const InvoiceEditorModal: React.FC<InvoiceEditorModalProps> = ({
  customers,
  products,
  existingInvoice,
  existingItems,
  onCancel,
  onSave
}) => {
  const [customerId, setCustomerId] = useState<number | null>(existingInvoice?.customerId || null);
  const [dueDateStr, setDueDateStr] = useState<string>(
    existingInvoice?.dueDate ? new Date(existingInvoice.dueDate).toISOString().split('T')[0] : ''
  );
  const [taxPercent, setTaxPercent] = useState<string>(
    existingInvoice && existingInvoice.subtotalPaise > 0
      ? ((existingInvoice.taxPaise * 100) / existingInvoice.subtotalPaise).toString()
      : '18'
  );
  const [discountAmount, setDiscountAmount] = useState<string>(
    existingInvoice ? (existingInvoice.discountPaise / 100).toString() : '0'
  );
  const [notes, setNotes] = useState<string>(existingInvoice?.notes || 'Thank you for your business!');

  const [lines, setLines] = useState<DraftLine[]>(
    existingItems && existingItems.length > 0
      ? existingItems.map((item) => ({
          id: Math.random().toString(),
          description: item.description,
          quantity: item.quantity.toString(),
          unitPrice: (item.unitPricePaise / 100).toString(),
          productId: item.productId
        }))
      : [
          {
            id: Math.random().toString(),
            description: '',
            quantity: '1',
            unitPrice: '',
            productId: null
          }
        ]
  );

  const addLine = () => {
    setLines([...lines, { id: Math.random().toString(), description: '', quantity: '1', unitPrice: '', productId: null }]);
  };

  const removeLine = (id: string) => {
    if (lines.length === 1) return;
    setLines(lines.filter((l) => l.id !== id));
  };

  const updateLine = (id: string, field: keyof DraftLine, value: any) => {
    setLines(
      lines.map((l) => {
        if (l.id !== id) return l;
        const updated = { ...l, [field]: value };
        if (field === 'productId') {
          const product = products.find((p) => p.id === Number(value));
          if (product) {
            updated.description = product.name;
            updated.unitPrice = (product.unitPricePaise / 100).toString();
          }
        }
        return updated;
      })
    );
  };

  // Calculations
  const subtotalPaise = lines.reduce((sum, line) => {
    const q = parseFloat(line.quantity) || 0;
    const p = parseFloat(line.unitPrice) || 0;
    return sum + Math.round(q * p * 100);
  }, 0);

  const taxPaise = Math.round(subtotalPaise * ((parseFloat(taxPercent) || 0) / 100));
  const discountPaise = Math.round((parseFloat(discountAmount) || 0) * 100);
  const totalPaise = Math.max(0, subtotalPaise + taxPaise - discountPaise);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (lines.length === 0) return;

    const invoiceItems: InvoiceItem[] = lines.map((l) => {
      const q = parseFloat(l.quantity) || 1;
      const p = Math.round((parseFloat(l.unitPrice) || 0) * 100);
      return {
        id: 0,
        invoiceId: existingInvoice ? existingInvoice.id : 0,
        description: l.description.trim() || 'Item',
        quantity: q,
        unitPricePaise: p,
        lineTotalPaise: Math.round(q * p),
        productId: l.productId
      };
    });

    const dueDateMillis = dueDateStr ? new Date(dueDateStr).getTime() : null;
    const invoiceNumber = existingInvoice ? existingInvoice.invoiceNumber : `INV-${Math.floor(1000 + Math.random() * 9000)}`;

    const invoice: Invoice = {
      id: existingInvoice ? existingInvoice.id : Date.now(),
      invoiceNumber,
      customerId,
      issueDate: existingInvoice ? existingInvoice.issueDate : Date.now(),
      dueDate: dueDateMillis,
      subtotalPaise,
      taxPaise,
      discountPaise,
      totalPaise,
      paidPaise: existingInvoice ? existingInvoice.paidPaise : 0,
      notes: notes.trim(),
      status: existingInvoice ? existingInvoice.status : 'UNPAID',
      createdAt: existingInvoice ? existingInvoice.createdAt : Date.now()
    };

    onSave(invoice, invoiceItems);
  };

  return (
    <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl max-w-3xl w-full p-6 shadow-2xl space-y-5 max-h-[90vh] flex flex-col">
        <div className="flex items-center justify-between border-b border-slate-100 pb-4">
          <div className="flex items-center space-x-2">
            <div className="bg-blue-100 text-blue-600 p-2 rounded-xl">
              <FileText className="w-5 h-5" />
            </div>
            <h3 className="font-bold text-xl text-slate-900">
              {existingInvoice ? `Edit Invoice #${existingInvoice.invoiceNumber}` : 'Create New Invoice'}
            </h3>
          </div>
          <button onClick={onCancel} className="text-slate-400 hover:text-slate-600">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="flex-1 overflow-y-auto space-y-4 pr-1">
          {/* Customer & Dates */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Select Customer</label>
              <select
                value={customerId || ''}
                onChange={(e) => setCustomerId(e.target.value ? Number(e.target.value) : null)}
                className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 bg-white"
              >
                <option value="">Walk-in customer (No specific account)</option>
                {customers.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} {c.phone ? `(${c.phone})` : ''}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Due Date</label>
              <input
                type="date"
                value={dueDateStr}
                onChange={(e) => setDueDateStr(e.target.value)}
                className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
            </div>
          </div>

          {/* Line Items */}
          <div className="space-y-3 pt-2">
            <div className="flex items-center justify-between">
              <label className="block text-xs font-bold uppercase tracking-wider text-slate-500">Invoice Items</label>
              <button
                type="button"
                onClick={addLine}
                className="text-blue-600 hover:text-blue-700 text-xs font-medium flex items-center space-x-1"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>Add Item</span>
              </button>
            </div>

            {lines.map((line, idx) => (
              <div key={line.id} className="p-3 bg-slate-50 rounded-xl border border-slate-100 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-slate-600">Item #{idx + 1}</span>
                  {lines.length > 1 && (
                    <button
                      type="button"
                      onClick={() => removeLine(line.id)}
                      className="text-rose-500 hover:text-rose-700 text-xs flex items-center space-x-1"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                      <span>Remove</span>
                    </button>
                  )}
                </div>

                <div className="grid grid-cols-1 md:grid-cols-12 gap-2">
                  <div className="md:col-span-4">
                    <select
                      value={line.productId || ''}
                      onChange={(e) => updateLine(line.id, 'productId', e.target.value ? Number(e.target.value) : null)}
                      className="w-full px-2.5 py-1.5 border border-slate-200 rounded-lg text-xs bg-white"
                    >
                      <option value="">Link inventory product...</option>
                      {products.map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.name} ({rupees(p.unitPricePaise)})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="md:col-span-5">
                    <input
                      type="text"
                      required
                      value={line.description}
                      onChange={(e) => updateLine(line.id, 'description', e.target.value)}
                      placeholder="Item description / name"
                      className="w-full px-2.5 py-1.5 border border-slate-200 rounded-lg text-xs bg-white"
                    />
                  </div>
                  <div className="md:col-span-1">
                    <input
                      type="number"
                      step="any"
                      required
                      value={line.quantity}
                      onChange={(e) => updateLine(line.id, 'quantity', e.target.value)}
                      placeholder="Qty"
                      className="w-full px-2.5 py-1.5 border border-slate-200 rounded-lg text-xs bg-white"
                    />
                  </div>
                  <div className="md:col-span-2">
                    <input
                      type="number"
                      step="0.01"
                      required
                      value={line.unitPrice}
                      onChange={(e) => updateLine(line.id, 'unitPrice', e.target.value)}
                      placeholder="Price ₹"
                      className="w-full px-2.5 py-1.5 border border-slate-200 rounded-lg text-xs bg-white"
                    />
                  </div>
                </div>
              </div>
            ))}
          </div>

          {/* Totals & Tax */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3 pt-2">
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Tax / GST (%)</label>
              <input
                type="number"
                value={taxPercent}
                onChange={(e) => setTaxPercent(e.target.value)}
                className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700 mb-1">Discount (₹)</label>
              <input
                type="number"
                value={discountAmount}
                onChange={(e) => setDiscountAmount(e.target.value)}
                className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm"
              />
            </div>
            <div className="bg-slate-900 text-white p-3 rounded-xl flex flex-col justify-center">
              <span className="text-xs text-slate-400">Total Invoice Amount</span>
              <span className="text-xl font-bold">{rupees(totalPaise)}</span>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-700 mb-1">Invoice Notes / Payment Terms</label>
            <textarea
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              rows={2}
              className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm resize-none"
            />
          </div>

          <div className="flex justify-end space-x-2 pt-3 border-t border-slate-100">
            <button
              type="button"
              onClick={onCancel}
              className="px-4 py-2 border border-slate-200 text-slate-700 rounded-xl text-sm font-medium hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="px-5 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-medium shadow"
            >
              Save Invoice
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
