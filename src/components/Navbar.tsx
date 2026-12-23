import React from 'react';
import { LayoutDashboard, Users, FileText, Package, Briefcase, Sparkles, Settings, Cloud } from 'lucide-react';

interface NavbarProps {
  currentTab: string;
  setTab: (tab: string) => void;
  lowStockCount: number;
}

export const Navbar: React.FC<NavbarProps> = ({ currentTab, setTab, lowStockCount }) => {
  const navItems = [
    { id: 'home', label: 'Dashboard', icon: LayoutDashboard },
    { id: 'customers', label: 'Customers', icon: Users },
    { id: 'invoices', label: 'Invoices', icon: FileText },
    { id: 'inventory', label: `Inventory ${lowStockCount > 0 ? `(${lowStockCount})` : ''}`, icon: Package, alert: lowStockCount > 0 },
    { id: 'operations', label: 'Operations', icon: Briefcase },
    { id: 'assistant', label: 'Rider AI', icon: Sparkles },
    { id: 'business', label: 'Profile', icon: Settings },
    { id: 'cloud', label: 'Cloud & Backup', icon: Cloud },
  ];

  return (
    <header className="bg-slate-900 text-white shadow-md sticky top-0 z-40">
      <div className="max-w-7xl mx-auto px-4 py-3 flex flex-col md:flex-row md:items-center md:justify-between gap-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center space-x-3 cursor-pointer" onClick={() => setTab('home')}>
            <div className="bg-blue-600 text-white p-2 rounded-lg font-bold text-lg tracking-wider">R</div>
            <div>
              <h1 className="text-xl font-bold leading-tight">R-Billing</h1>
              <p className="text-xs text-slate-400">Offline & Cloud Business Workspace</p>
            </div>
          </div>
        </div>

        <nav className="flex items-center overflow-x-auto pb-1 md:pb-0 space-x-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = currentTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => setTab(item.id)}
                className={`flex items-center space-x-1.5 px-3 py-2 rounded-lg text-sm font-medium whitespace-nowrap transition-colors relative ${
                  isActive
                    ? 'bg-blue-600 text-white shadow'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`}
              >
                <Icon className="w-4 h-4" />
                <span>{item.label}</span>
                {item.alert && !isActive && (
                  <span className="absolute top-1 right-1 w-2 h-2 bg-amber-500 rounded-full animate-pulse" />
                )}
              </button>
            );
          })}
        </nav>
      </div>
    </header>
  );
};
