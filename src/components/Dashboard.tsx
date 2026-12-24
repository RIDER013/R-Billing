import React from 'react';
import { Customer, Invoice, Product, BusinessProfile } from '../types';
import { rupees } from '../storage';
import { FilePlus, Users, Package, FileText, Briefcase, Sparkles, TrendingUp, AlertTriangle, Cloud } from 'lucide-react';

interface DashboardProps {
  customers: Customer[];
  invoices: Invoice[];
  products: Product[];
  lowStockCount: number;
  profile: BusinessProfile;
  setTab: (tab: string) => void;
  openNewInvoice: () => void;
  openNewCustomer: () => void;
  openNewProduct: () => void;
}

export const Dashboard: React.FC<DashboardProps> = ({
  customers,
  invoices,
  products,
  lowStockCount,
  profile,
  setTab,
  openNewInvoice,
  openNewCustomer,
  openNewProduct
}) => {
  const totalBilled = invoices.reduce((sum, inv) => sum + inv.totalPaise, 0);
  const totalPaid = invoices.reduce((sum, inv) => sum + inv.paidPaise, 0);
  const totalOutstanding = Math.max(0, totalBilled - totalPaid);

  return (
    <div className="space-y-6 max-w-7xl mx-auto px-4 py-6 text-slate-100">
      {/* Business Banner */}
      <div className="bg-gradient-to-r from-[#123f91] via-[#2837a4] to-[#55258c] text-white rounded-2xl p-6 shadow-xl flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
        <div>
          <span className="bg-blue-600/60 text-blue-200 text-xs px-2.5 py-1 rounded-full font-medium">Business Workspace</span>
          <h2 className="text-2xl md:text-3xl font-extrabold mt-1">{profile.name}</h2>
          <p className="text-slate-300 text-sm mt-0.5">{profile.address} • {profile.phone} • GSTIN: {profile.gstin || 'Unregistered'}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            onClick={openNewInvoice}
            className="bg-blue-500 hover:bg-blue-600 text-white px-4 py-2.5 rounded-xl font-medium text-sm flex items-center space-x-2 shadow transition"
          >
            <FilePlus className="w-4 h-4" />
            <span>Create Invoice</span>
          </button>
          <button
            onClick={() => setTab('operations')}
            className="bg-violet-600 hover:bg-violet-500 text-white px-4 py-2.5 rounded-xl font-medium text-sm flex items-center space-x-2 shadow transition"
          >
            <Briefcase className="w-4 h-4" />
            <span>Operations</span>
          </button>
        </div>
      </div>

      {/* Stats Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-[#121e3b] rounded-xl p-5 shadow-sm border border-blue-300/10 flex items-center justify-between">
          <div>
            <p className="text-sm font-medium text-slate-400">Total Billed</p>
            <h3 className="text-2xl font-bold text-white mt-1">{rupees(totalBilled)}</h3>
            <p className="text-xs text-slate-400 mt-1">{invoices.length} total invoices</p>
          </div>
          <div className="bg-blue-500/15 text-blue-300 p-3 rounded-xl">
            <TrendingUp className="w-6 h-6" />
          </div>
        </div>

        <div className="bg-[#121e3b] rounded-xl p-5 shadow-sm border border-blue-300/10 flex items-center justify-between">
          <div>
            <p className="text-sm font-medium text-slate-400">Payments Received</p>
            <h3 className="text-2xl font-bold text-emerald-600 mt-1">{rupees(totalPaid)}</h3>
            <p className="text-xs text-slate-400 mt-1">Successfully collected</p>
          </div>
          <div className="bg-emerald-500/15 text-emerald-300 p-3 rounded-xl">
            <FileText className="w-6 h-6" />
          </div>
        </div>

        <div className="bg-[#121e3b] rounded-xl p-5 shadow-sm border border-blue-300/10 flex items-center justify-between">
          <div>
            <p className="text-sm font-medium text-slate-400">Outstanding Balance</p>
            <h3 className="text-2xl font-bold text-amber-600 mt-1">{rupees(totalOutstanding)}</h3>
            <p className="text-xs text-slate-400 mt-1">Pending collection</p>
          </div>
          <div className="bg-amber-500/15 text-amber-300 p-3 rounded-xl">
            <AlertTriangle className="w-6 h-6" />
          </div>
        </div>

        <div className="bg-[#121e3b] rounded-xl p-5 shadow-sm border border-blue-300/10 flex items-center justify-between">
          <div>
            <p className="text-sm font-medium text-slate-400">Total Customers</p>
            <h3 className="text-2xl font-bold text-white mt-1">{customers.length}</h3>
            <p className="text-xs text-slate-400 mt-1">Active accounts</p>
          </div>
          <div className="bg-indigo-500/15 text-indigo-300 p-3 rounded-xl">
            <Users className="w-6 h-6" />
          </div>
        </div>
      </div>

      {/* Quick Action Navigation Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div 
          onClick={() => setTab('invoices')}
          className="bg-[#121e3b] rounded-xl p-6 shadow-sm border border-blue-300/10 hover:shadow-lg hover:shadow-blue-950/30 transition cursor-pointer flex items-center space-x-4"
        >
          <div className="bg-blue-500/20 text-blue-300 p-4 rounded-xl">
            <FileText className="w-8 h-8" />
          </div>
          <div>
            <h3 className="font-bold text-lg text-white">Manage Invoices</h3>
            <p className="text-sm text-slate-400">Create, edit, print PDF, record payments & reminders</p>
          </div>
        </div>

        <div 
          onClick={() => setTab('inventory')}
          className="bg-[#121e3b] rounded-xl p-6 shadow-sm border border-blue-300/10 hover:shadow-lg hover:shadow-blue-950/30 transition cursor-pointer flex items-center space-x-4 relative"
        >
          {lowStockCount > 0 && (
            <span className="absolute top-4 right-4 bg-amber-500 text-white text-xs px-2 py-0.5 rounded-full font-medium">
              {lowStockCount} Low Stock
            </span>
          )}
          <div className="bg-emerald-500/20 text-emerald-300 p-4 rounded-xl">
            <Package className="w-8 h-8" />
          </div>
          <div>
            <h3 className="font-bold text-lg text-white">Inventory & Stock</h3>
            <p className="text-sm text-slate-400">Products, barcodes, SKUs & stock level alerts</p>
          </div>
        </div>

        <div 
          onClick={() => setTab('assistant')}
          className="bg-[#121e3b] rounded-xl p-6 shadow-sm border border-blue-300/10 hover:shadow-lg hover:shadow-blue-950/30 transition cursor-pointer flex items-center space-x-4"
        >
          <div className="bg-purple-500/20 text-purple-300 p-4 rounded-xl">
            <Sparkles className="w-8 h-8" />
          </div>
          <div>
            <h3 className="font-bold text-lg text-white">Rider Smart Assistant</h3>
            <p className="text-sm text-slate-400">AI insights, revenue summaries & business advice</p>
          </div>
        </div>
      </div>

      {/* Secondary Quick Actions & Recent Invoices */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="bg-[#121e3b] rounded-xl p-6 shadow-sm border border-blue-300/10 lg:col-span-2">
          <div className="flex items-center justify-between mb-4">
            <h3 className="font-bold text-lg text-white">Recent Invoices</h3>
            <button onClick={() => setTab('invoices')} className="text-blue-600 text-sm font-medium hover:underline">
              View all
            </button>
          </div>
          {invoices.length === 0 ? (
            <p className="text-slate-400 text-sm py-8 text-center">No invoices created yet.</p>
          ) : (
            <div className="space-y-3">
              {invoices.slice(0, 5).map((inv) => {
                const customer = customers.find((c) => c.id === inv.customerId);
                return (
                  <div key={inv.id} className="flex items-center justify-between p-3 rounded-lg bg-[#1b2a4c] border border-blue-300/10">
                    <div>
                      <div className="flex items-center space-x-2">
                        <span className="font-bold text-white">{inv.invoiceNumber}</span>
                        <span className={`text-xs px-2 py-0.5 rounded font-semibold ${
                          inv.status === 'PAID' ? 'bg-emerald-100 text-emerald-800' :
                          inv.status === 'PARTIAL' ? 'bg-amber-100 text-amber-800' : 'bg-rose-100 text-rose-800'
                        }`}>
                          {inv.status}
                        </span>
                      </div>
                      <p className="text-xs text-slate-400 mt-0.5">{customer?.name || 'Walk-in customer'}</p>
                    </div>
                    <div className="text-right">
                      <p className="font-bold text-white">{rupees(inv.totalPaise)}</p>
                      <p className="text-xs text-slate-400">Paid: {rupees(inv.paidPaise)}</p>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Quick Menu */}
        <div className="bg-[#121e3b] rounded-xl p-6 shadow-sm border border-blue-300/10 flex flex-col justify-between">
          <div>
            <h3 className="font-bold text-lg text-white mb-4">Quick Shortcuts</h3>
            <div className="space-y-2.5">
              <button
                onClick={openNewCustomer}
                className="w-full text-left px-4 py-2.5 rounded-lg bg-[#1b2a4c] hover:bg-[#263b66] text-slate-200 font-medium text-sm flex items-center justify-between transition"
              >
                <span>Add New Customer</span>
                <Users className="w-4 h-4 text-slate-400" />
              </button>
              <button
                onClick={openNewProduct}
                className="w-full text-left px-4 py-2.5 rounded-lg bg-[#1b2a4c] hover:bg-[#263b66] text-slate-200 font-medium text-sm flex items-center justify-between transition"
              >
                <span>Add Product / Item</span>
                <Package className="w-4 h-4 text-slate-400" />
              </button>
              <button
                onClick={() => setTab('operations')}
                className="w-full text-left px-4 py-2.5 rounded-lg bg-[#1b2a4c] hover:bg-[#263b66] text-slate-200 font-medium text-sm flex items-center justify-between transition"
              >
                <span>Suppliers & Expenses</span>
                <Briefcase className="w-4 h-4 text-slate-400" />
              </button>
              <button
                onClick={() => setTab('cloud')}
                className="w-full text-left px-4 py-2.5 rounded-lg bg-[#1b2a4c] hover:bg-[#263b66] text-slate-200 font-medium text-sm flex items-center justify-between transition"
              >
                <span>Backup & Restore Data</span>
                <Cloud className="w-4 h-4 text-slate-400" />
              </button>
            </div>
          </div>
          <div className="mt-6 pt-4 border-t border-blue-300/10">
            <p className="text-xs text-slate-400 text-center">R-Billing • Secure Offline & Cloud Storage</p>
          </div>
        </div>
      </div>
    </div>
  );
};
