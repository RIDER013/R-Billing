import React, { useState } from 'react';
import { Product } from '../types';
import { rupees } from '../storage';
import { PackagePlus, Search, AlertTriangle, Edit3, Trash2, X, BarChart2 } from 'lucide-react';

interface InventoryViewProps {
  products: Product[];
  salesSummary: { productId: number; totalSold: number }[];
  lowStockCount: number;
  onSaveProduct: (product: Product) => void;
  onDeleteProduct: (product: Product) => void;
}

export const InventoryView: React.FC<InventoryViewProps> = ({
  products,
  salesSummary,
  lowStockCount,
  onSaveProduct,
  onDeleteProduct
}) => {
  const [query, setQuery] = useState('');
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);

  // Form state
  const [name, setName] = useState('');
  const [sku, setSku] = useState('');
  const [barcode, setBarcode] = useState('');
  const [unitPrice, setUnitPrice] = useState('');
  const [costPrice, setCostPrice] = useState('');
  const [stockQuantity, setStockQuantity] = useState('');
  const [lowStockThreshold, setLowStockThreshold] = useState('5');
  const [category, setCategory] = useState('Spares');

  const openAddModal = () => {
    setEditingProduct(null);
    setName('');
    setSku(`SKU-${Math.floor(1000 + Math.random() * 9000)}`);
    setBarcode(`890${Math.floor(1000000000 + Math.random() * 9000000000)}`);
    setUnitPrice('');
    setCostPrice('');
    setStockQuantity('10');
    setLowStockThreshold('5');
    setCategory('Spares');
    setIsModalOpen(true);
  };

  const openEditModal = (p: Product) => {
    setEditingProduct(p);
    setName(p.name);
    setSku(p.sku);
    setBarcode(p.barcode);
    setUnitPrice((p.unitPricePaise / 100).toString());
    setCostPrice((p.costPricePaise / 100).toString());
    setStockQuantity(p.stockQuantity.toString());
    setLowStockThreshold(p.lowStockThreshold.toString());
    setCategory(p.category || 'Spares');
    setIsModalOpen(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    const pricePaise = Math.round((parseFloat(unitPrice) || 0) * 100);
    const costPaise = Math.round((parseFloat(costPrice) || 0) * 100);
    const qty = parseInt(stockQuantity) || 0;
    const threshold = parseInt(lowStockThreshold) || 5;

    const product: Product = {
      id: editingProduct ? editingProduct.id : Date.now(),
      name: name.trim(),
      sku: sku.trim() || `SKU-${Date.now().toString().slice(-4)}`,
      barcode: barcode.trim(),
      unitPricePaise: pricePaise,
      costPricePaise: costPaise,
      stockQuantity: qty,
      lowStockThreshold: threshold,
      category: category.trim() || 'Spares',
      createdAt: editingProduct ? editingProduct.createdAt : Date.now()
    };
    onSaveProduct(product);
    setIsModalOpen(false);
  };

  const filteredProducts = products.filter(
    (p) =>
      p.name.toLowerCase().includes(query.toLowerCase()) ||
      p.sku.toLowerCase().includes(query.toLowerCase()) ||
      p.barcode.toLowerCase().includes(query.toLowerCase()) ||
      p.category.toLowerCase().includes(query.toLowerCase())
  );

  return (
    <div className="max-w-7xl mx-auto px-4 py-6 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center space-x-2">
            <h2 className="text-2xl font-bold text-slate-900">Inventory Management</h2>
            {lowStockCount > 0 && (
              <span className="bg-amber-100 text-amber-800 text-xs px-2.5 py-0.5 rounded-full font-semibold flex items-center space-x-1">
                <AlertTriangle className="w-3.5 h-3.5" />
                <span>{lowStockCount} Low Stock</span>
              </span>
            )}
          </div>
          <p className="text-sm text-slate-500">Track stock levels, barcodes, SKUs, and unit pricing</p>
        </div>
        <button
          onClick={openAddModal}
          className="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2.5 rounded-xl font-medium text-sm flex items-center space-x-2 shadow transition"
        >
          <PackagePlus className="w-4 h-4" />
          <span>Add Product</span>
        </button>
      </div>

      {/* Search Bar */}
      <div className="bg-white p-4 rounded-xl shadow-sm border border-slate-100 flex items-center space-x-3">
        <Search className="w-5 h-5 text-slate-400" />
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search by product name, SKU, barcode or category..."
          className="w-full bg-transparent border-none outline-none text-slate-900 placeholder:text-slate-400 text-sm"
        />
      </div>

      {/* Products Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {filteredProducts.length === 0 ? (
          <div className="col-span-full bg-white rounded-xl p-12 text-center text-slate-400 border border-slate-100">
            No products found.
          </div>
        ) : (
          filteredProducts.map((product) => {
            const isLowStock = product.stockQuantity <= product.lowStockThreshold;
            const salesRecord = salesSummary.find((s) => s.productId === product.id);
            const totalSold = salesRecord ? salesRecord.totalSold : 0;

            return (
              <div
                key={product.id}
                className={`bg-white rounded-xl p-5 shadow-sm border ${
                  isLowStock ? 'border-amber-200 bg-amber-50/20' : 'border-slate-100'
                } flex flex-col justify-between`}
              >
                <div>
                  <div className="flex items-start justify-between">
                    <div>
                      <span className="text-xs font-mono bg-slate-100 text-slate-600 px-2 py-0.5 rounded">
                        {product.sku}
                      </span>
                      <h3 className="font-bold text-lg text-slate-900 mt-1">{product.name}</h3>
                    </div>
                    {isLowStock && (
                      <span className="bg-amber-100 text-amber-800 text-xs px-2 py-0.5 rounded font-semibold flex items-center space-x-1">
                        <AlertTriangle className="w-3 h-3" />
                        <span>Low Stock</span>
                      </span>
                    )}
                  </div>

                  <div className="mt-4 grid grid-cols-2 gap-2 text-sm bg-slate-50 p-3 rounded-xl border border-slate-100">
                    <div>
                      <p className="text-xs text-slate-500">Unit Price</p>
                      <p className="font-bold text-slate-900">{rupees(product.unitPricePaise)}</p>
                    </div>
                    <div>
                      <p className="text-xs text-slate-500">Stock Qty</p>
                      <p className={`font-bold ${isLowStock ? 'text-amber-600' : 'text-slate-900'}`}>
                        {product.stockQuantity} units
                      </p>
                    </div>
                  </div>

                  <div className="mt-2 flex items-center justify-between text-xs text-slate-500 px-1">
                    <span>Category: {product.category}</span>
                    <span className="flex items-center space-x-1">
                      <BarChart2 className="w-3.5 h-3.5 text-blue-500" />
                      <span>{totalSold} sold</span>
                    </span>
                  </div>
                </div>

                <div className="mt-5 pt-4 border-t border-slate-100 flex items-center justify-between">
                  <span className="text-xs text-slate-400 font-mono">Barcode: {product.barcode || 'N/A'}</span>
                  <div className="flex items-center space-x-2">
                    <button
                      onClick={() => openEditModal(product)}
                      className="p-1.5 text-slate-500 hover:text-blue-600 rounded hover:bg-slate-50"
                      title="Edit product"
                    >
                      <Edit3 className="w-4 h-4" />
                    </button>
                    <button
                      onClick={() => onDeleteProduct(product)}
                      className="p-1.5 text-slate-500 hover:text-rose-600 rounded hover:bg-slate-50"
                      title="Delete product"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Add / Edit Product Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 bg-slate-900/50 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between">
              <h3 className="font-bold text-lg text-slate-900">
                {editingProduct ? 'Edit Product' : 'Add New Product'}
              </h3>
              <button onClick={() => setIsModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleSave} className="space-y-4">
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Product Name *</label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Heavy Duty Brake Pad Set"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                />
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">SKU Code</label>
                  <input
                    type="text"
                    value={sku}
                    onChange={(e) => setSku(e.target.value)}
                    placeholder="e.g. BP-01"
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm font-mono focus:outline-none focus:ring-2 focus:ring-blue-500"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">Barcode</label>
                  <input
                    type="text"
                    value={barcode}
                    onChange={(e) => setBarcode(e.target.value)}
                    placeholder="e.g. 8901234567891"
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm font-mono focus:outline-none focus:ring-2 focus:ring-blue-500"
                  />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">Unit Price (₹) *</label>
                  <input
                    type="number"
                    step="0.01"
                    required
                    value={unitPrice}
                    onChange={(e) => setUnitPrice(e.target.value)}
                    placeholder="1250.00"
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">Cost Price (₹)</label>
                  <input
                    type="number"
                    step="0.01"
                    value={costPrice}
                    onChange={(e) => setCostPrice(e.target.value)}
                    placeholder="900.00"
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                  />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">Stock Quantity *</label>
                  <input
                    type="number"
                    required
                    value={stockQuantity}
                    onChange={(e) => setStockQuantity(e.target.value)}
                    placeholder="24"
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-700 mb-1">Low Stock Alert Limit</label>
                  <input
                    type="number"
                    required
                    value={lowStockThreshold}
                    onChange={(e) => setLowStockThreshold(e.target.value)}
                    placeholder="5"
                    className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Category</label>
                <input
                  type="text"
                  value={category}
                  onChange={(e) => setCategory(e.target.value)}
                  placeholder="e.g. Spares, Lubricants"
                  className="w-full px-3 py-2 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                />
              </div>
              <div className="flex justify-end space-x-2 pt-2">
                <button
                  type="button"
                  onClick={() => setIsModalOpen(false)}
                  className="px-4 py-2 border border-slate-200 text-slate-700 rounded-xl text-sm font-medium hover:bg-slate-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-medium shadow"
                >
                  Save Product
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
