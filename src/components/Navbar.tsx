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
    <header className="bg-gradient-to-r from-violet-600 via-indigo-600 to-blue-600 text-white shadow-lg sticky top-0 z-40">
      <div className="max-w-7xl mx-auto px-4 py-3 flex flex-col md:flex-row md:items-center md:justify-between gap-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center space-x-3 cursor-pointer group" onClick={() => setTab('home')}>
            <div className="bg-white/20 backdrop-blur-md text-white p-2.5 rounded-xl font-extrabold text-lg tracking-wider shadow-inner group-hover:bg-white/30 transition">
              R
            </div>
            <div>
              <h1 className="text-xl font-extrabold leading-tight tracking-wide">R-Billing</h1>
              <p className="text-xs text-violet-100 font-medium">Colorful GST & Inventory Workspace</p>
            </div>
          </div>
        </div>

        <nav className="flex items-center overflow-x-auto pb-1 md:pb-0 space-x-1.5">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = currentTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => setTab(item.id)}
                className={`flex items-center space-x-1.5 px-3.5 py-2 rounded-xl text-sm font-semibold whitespace-nowrap transition-all relative ${
                  isActive
                    ? 'bg-white text-indigo-700 shadow-md ring-2 ring-white/50'
                    : 'text-violet-100 hover:bg-white/10 hover:text-white'
                }`}
              >
                <Icon className="w-4 h-4" />
                <span>{item.label}</span>
                {item.alert && !isActive && (
                  <span className="absolute top-1 right-1 w-2.5 h-2.5 bg-amber-400 rounded-full animate-ping" />
                )}
              </button>
            );
          })}
        </nav>
      </div>
    </header>
  );
};
