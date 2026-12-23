import React, { useState } from 'react';
import { Invoice, Customer, Product } from '../types';
import { rupees } from '../storage';
import { Sparkles, Bot, AlertTriangle, TrendingUp, CheckCircle, Send } from 'lucide-react';

interface AssistantViewProps {
  invoices: Invoice[];
  customers: Customer[];
  products: Product[];
  onRemindCustomer: (inv: Invoice, customerName: string) => void;
}

export const AssistantView: React.FC<AssistantViewProps> = ({
  invoices,
  customers,
  products,
  onRemindCustomer
}) => {
  const [messages, setMessages] = useState<Array<{ role: 'ai' | 'user'; text: string }>>([
    {
      role: 'ai',
      text: 'Hello! I am your RIDER Smart Business Assistant. I analyze your invoices, inventory, and pending payments to help you grow your business. How can I help you today?'
    }
  ]);
  const [input, setInput] = useState('');

  const totalBilled = invoices.reduce((sum, inv) => sum + inv.totalPaise, 0);
  const totalPaid = invoices.reduce((sum, inv) => sum + inv.paidPaise, 0);
  const outstanding = Math.max(0, totalBilled - totalPaid);
  const lowStockProducts = products.filter((p) => p.stockQuantity <= p.lowStockThreshold);
  const unpaidInvoices = invoices.filter((inv) => inv.status !== 'PAID');

  const handleSend = (e: React.FormEvent) => {
    e.preventDefault();
    if (!input.trim()) return;

    const userText = input.trim();
    const newMessages = [...messages, { role: 'user' as const, text: userText }];
    setMessages(newMessages);
    setInput('');

    // Generate intelligent response based on queries
    setTimeout(() => {
      let reply = "I'm analyzing your business data. ";
      const lower = userText.toLowerCase();

      if (lower.includes('outstanding') || lower.includes('dues') || lower.includes('pending')) {
        reply = `You currently have ${rupees(outstanding)} in total outstanding payments across ${unpaidInvoices.length} unpaid or partial invoices.`;
      } else if (lower.includes('stock') || lower.includes('inventory')) {
        reply = `You have ${products.length} products in inventory, with ${lowStockProducts.length} items currently below their low stock threshold.`;
      } else if (lower.includes('revenue') || lower.includes('sales') || lower.includes('billed')) {
        reply = `Your total billed revenue is ${rupees(totalBilled)}, with ${rupees(totalPaid)} successfully collected so far.`;
      } else {
        reply = `Based on your records: ${customers.length} customers, ${invoices.length} invoices (${rupees(totalBilled)} total), and ${products.length} products in catalog. All offline systems are operating smoothly!`;
      }

      setMessages([...newMessages, { role: 'ai', text: reply }]);
    }, 600);
  };

  return (
    <div className="max-w-7xl mx-auto px-4 py-6 space-y-6">
      <div className="flex items-center space-x-3">
        <div className="bg-purple-600 text-white p-3 rounded-2xl shadow-lg">
          <Sparkles className="w-6 h-6" />
        </div>
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Rider Smart Assistant</h2>
          <p className="text-sm text-slate-500">Intelligent business analysis, payment reminders & stock recommendations</p>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Insights & Reminders Column */}
        <div className="space-y-4">
          <div className="bg-white rounded-xl p-5 shadow-sm border border-slate-100 space-y-3">
            <h3 className="font-bold text-slate-900 flex items-center space-x-2">
              <AlertTriangle className="w-4 h-4 text-amber-500" />
              <span>Pending Dues & Reminders</span>
            </h3>
            {unpaidInvoices.length === 0 ? (
              <p className="text-xs text-slate-400">All invoices are fully paid! Great job.</p>
            ) : (
              unpaidInvoices.map((inv) => {
                const customer = customers.find((c) => c.id === inv.customerId);
                const balance = Math.max(0, inv.totalPaise - inv.paidPaise);
                return (
                  <div key={inv.id} className="p-3 bg-amber-50/50 rounded-xl border border-amber-100 flex items-center justify-between text-xs">
                    <div>
                      <span className="font-bold text-slate-900">#{inv.invoiceNumber}</span>
                      <p className="text-slate-600 mt-0.5">{customer?.name || 'Customer'} • {rupees(balance)}</p>
                    </div>
                    <button
                      onClick={() => onRemindCustomer(inv, customer?.name || 'Customer')}
                      className="px-2.5 py-1.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg font-medium shadow"
                    >
                      Remind
                    </button>
                  </div>
                );
              })
            )}
          </div>

          <div className="bg-white rounded-xl p-5 shadow-sm border border-slate-100 space-y-3">
            <h3 className="font-bold text-slate-900 flex items-center space-x-2">
              <TrendingUp className="w-4 h-4 text-emerald-500" />
              <span>Inventory Stock Alerts</span>
            </h3>
            {lowStockProducts.length === 0 ? (
              <p className="text-xs text-slate-400">All product stock levels are healthy.</p>
            ) : (
              lowStockProducts.map((p) => (
                <div key={p.id} className="p-3 bg-rose-50/50 rounded-xl border border-rose-100 flex items-center justify-between text-xs">
                  <div>
                    <span className="font-bold text-slate-900">{p.name}</span>
                    <p className="text-rose-600 mt-0.5 font-medium">Only {p.stockQuantity} units left</p>
                  </div>
                  <span className="text-xs font-mono text-slate-400">{p.sku}</span>
                </div>
              ))
            )}
          </div>
        </div>

        {/* Chatbot Interface */}
        <div className="lg:col-span-2 bg-white rounded-xl shadow-sm border border-slate-100 flex flex-col h-[520px]">
          <div className="p-4 border-b border-slate-100 flex items-center space-x-2">
            <Bot className="w-5 h-5 text-purple-600" />
            <span className="font-bold text-slate-900 text-sm">Rider AI Business Expert</span>
          </div>

          <div className="flex-1 overflow-y-auto p-4 space-y-4">
            {messages.map((msg, idx) => (
              <div
                key={idx}
                className={`flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}
              >
                <div
                  className={`max-w-[80%] rounded-2xl px-4 py-3 text-sm ${
                    msg.role === 'user'
                      ? 'bg-blue-600 text-white rounded-br-none'
                      : 'bg-slate-100 text-slate-800 rounded-bl-none'
                  }`}
                >
                  {msg.text}
                </div>
              </div>
            ))}
          </div>

          <form onSubmit={handleSend} className="p-3 border-t border-slate-100 flex items-center space-x-2">
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask about revenue, stock, outstanding dues..."
              className="flex-1 px-4 py-2.5 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-purple-500"
            />
            <button
              type="submit"
              className="bg-purple-600 hover:bg-purple-700 text-white p-2.5 rounded-xl shadow transition"
            >
              <Send className="w-4 h-4" />
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};
