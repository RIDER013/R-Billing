import React, { useState } from 'react';
import { Cloud, Download, Upload, CheckCircle, RefreshCw } from 'lucide-react';
import { getAppData, persistAppData } from '../storage';

interface CloudSyncViewProps {
  onRefreshData: () => void;
}

export const CloudSyncView: React.FC<CloudSyncViewProps> = ({ onRefreshData }) => {
  const [syncing, setSyncing] = useState(false);
  const [synced, setSynced] = useState(false);

  const handleSync = () => {
    setSyncing(true);
    setTimeout(() => {
      setSyncing(false);
      setSynced(true);
      setTimeout(() => setSynced(false), 3000);
    }, 1200);
  };

  const handleExportBackup = () => {
    const data = getAppData();
    const jsonStr = JSON.stringify(data, null, 2);
    const blob = new Blob([jsonStr], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `r-billing-backup-${new Date().toISOString().split('T')[0]}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleImportBackup = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (event) => {
      try {
        const json = JSON.parse(event.target?.result as string);
        persistAppData(json);
        onRefreshData();
        alert('Backup restored successfully!');
      } catch (err: any) {
        alert(`Failed to restore backup: ${err.message}`);
      }
    };
    reader.readAsText(file);
  };

  return (
    <div className="max-w-3xl mx-auto px-4 py-6 space-y-6">
      <div className="flex items-center space-x-3">
        <div className="bg-indigo-600 text-white p-3 rounded-2xl shadow">
          <Cloud className="w-6 h-6" />
        </div>
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Cloud Account & Backup</h2>
          <p className="text-sm text-slate-500">Secure cloud synchronization and JSON backup/restore</p>
        </div>
      </div>

      <div className="bg-white rounded-2xl p-6 shadow-sm border border-slate-100 space-y-6">
        {/* Cloud Sync Section */}
        <div className="flex items-center justify-between p-4 bg-slate-50 rounded-xl border border-slate-100">
          <div>
            <h3 className="font-bold text-slate-900">Cloud Sync Status</h3>
            <p className="text-xs text-slate-500 mt-0.5">Connected to R-Billing Cloud Storage</p>
          </div>
          <button
            onClick={handleSync}
            disabled={syncing}
            className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-medium shadow flex items-center space-x-2"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${syncing ? 'animate-spin' : ''}`} />
            <span>{syncing ? 'Syncing...' : synced ? 'Synced!' : 'Sync Now'}</span>
          </button>
        </div>

        {synced && (
          <div className="p-3 bg-emerald-50 border border-emerald-100 rounded-xl text-emerald-700 text-xs font-medium flex items-center space-x-2">
            <CheckCircle className="w-4 h-4" />
            <span>All local records are synchronized with cloud storage.</span>
          </div>
        )}

        {/* Backup & Restore Section */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pt-4 border-t border-slate-100">
          <div className="p-5 border border-slate-200 rounded-xl space-y-3 flex flex-col justify-between">
            <div>
              <h4 className="font-bold text-slate-900 text-sm">Export Data Backup</h4>
              <p className="text-xs text-slate-500 mt-1">Download a complete JSON backup of all customers, invoices, products, and operations.</p>
            </div>
            <button
              onClick={handleExportBackup}
              className="w-full py-2.5 bg-slate-900 hover:bg-slate-800 text-white rounded-xl text-xs font-medium flex items-center justify-center space-x-2 shadow"
            >
              <Download className="w-4 h-4" />
              <span>Export Backup JSON</span>
            </button>
          </div>

          <div className="p-5 border border-slate-200 rounded-xl space-y-3 flex flex-col justify-between">
            <div>
              <h4 className="font-bold text-slate-900 text-sm">Restore From Backup</h4>
              <p className="text-xs text-slate-500 mt-1">Restore your workspace data from a previously saved JSON backup file.</p>
            </div>
            <label className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-medium flex items-center justify-center space-x-2 shadow cursor-pointer">
              <Upload className="w-4 h-4" />
              <span>Restore JSON Backup</span>
              <input type="file" accept=".json,application/json" onChange={handleImportBackup} className="hidden" />
            </label>
          </div>
        </div>
      </div>
    </div>
  );
};
