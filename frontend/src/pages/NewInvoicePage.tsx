import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  CheckCircle2,
  Download,
  Loader2,
  Minus,
  Plus,
  Search,
  Trash2,
} from 'lucide-react';
import { apiClient, extractApiError } from '../api/client';
import type { Invoice, Product } from '../types/api';
import { formatCurrency } from '../utils/format';

interface CartLine {
  product: Product;
  quantity: number;
}

function roundMoney(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

export function NewInvoicePage() {
  const [products, setProducts] = useState<Product[]>([]);
  const [loadingProducts, setLoadingProducts] = useState(true);
  const [catalogSearch, setCatalogSearch] = useState('');

  const [customerName, setCustomerName] = useState('');
  const [discountPercent, setDiscountPercent] = useState('0');
  const [taxPercent, setTaxPercent] = useState('0');
  const [cart, setCart] = useState<CartLine[]>([]);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [createdInvoice, setCreatedInvoice] = useState<Invoice | null>(null);
  const [downloadingPdf, setDownloadingPdf] = useState(false);

  const loadCatalog = useCallback(async () => {
    setLoadingProducts(true);
    try {
      const res = await apiClient.get<Product[]>('/products');
      setProducts(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoadingProducts(false);
    }
  }, []);

  useEffect(() => {
    loadCatalog();
  }, [loadCatalog]);

  const filteredCatalog = useMemo(() => {
    const q = catalogSearch.trim().toLowerCase();
    if (!q) return products;
    return products.filter(
      (p) =>
        p.name.toLowerCase().includes(q) ||
        p.sku.toLowerCase().includes(q) ||
        p.category.toLowerCase().includes(q)
    );
  }, [products, catalogSearch]);

  const addProductToCart = (product: Product) => {
    setError(null);
    setCreatedInvoice(null);
    setCart((prev) => {
      const existing = prev.find((line) => line.product.id === product.id);
      if (existing) {
        return prev.map((line) =>
          line.product.id === product.id
            ? { ...line, quantity: line.quantity + 1 }
            : line
        );
      }
      return [...prev, { product, quantity: 1 }];
    });
  };

  const updateLineQuantity = (productId: number, nextQty: number) => {
    if (nextQty < 1) return;
    setCart((prev) =>
      prev.map((line) =>
        line.product.id === productId ? { ...line, quantity: nextQty } : line
      )
    );
  };

  const removeLine = (productId: number) => {
    setCart((prev) => prev.filter((line) => line.product.id !== productId));
  };

  const parsedDiscount = Math.min(100, Math.max(0, parseFloat(discountPercent) || 0));
  const parsedTax = Math.min(100, Math.max(0, parseFloat(taxPercent) || 0));

  const totals = useMemo(() => {
    const subtotal = roundMoney(
      cart.reduce((sum, line) => sum + Number(line.product.price) * line.quantity, 0)
    );
    const discountAmount = roundMoney((subtotal * parsedDiscount) / 100);
    const taxable = roundMoney(subtotal - discountAmount);
    const taxAmount = roundMoney((taxable * parsedTax) / 100);
    const grandTotal = roundMoney(taxable + taxAmount);
    return { subtotal, discountAmount, taxAmount, grandTotal };
  }, [cart, parsedDiscount, parsedTax]);

  const handleSubmitInvoice = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!customerName.trim()) {
      setError('Please enter a customer name.');
      return;
    }
    if (cart.length === 0) {
      setError('Add at least one product to create an invoice.');
      return;
    }

    setSubmitting(true);
    try {
      const res = await apiClient.post<Invoice>('/invoices', {
        customerName: customerName.trim(),
        discountPercent: parsedDiscount,
        taxPercent: parsedTax,
        items: cart.map((line) => ({
          productId: line.product.id,
          quantity: line.quantity,
        })),
      });

      setCreatedInvoice(res.data);
      setCart([]);
      setCustomerName('');
      setDiscountPercent('0');
      setTaxPercent('0');
      await loadCatalog();
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDownloadPdf = async (invoice: Invoice) => {
    setDownloadingPdf(true);
    try {
      const res = await apiClient.get<Blob>(`/invoices/${invoice.id}/pdf`, {
        responseType: 'blob',
      });
      const blobUrl = URL.createObjectURL(res.data);
      const link = document.createElement('a');
      link.href = blobUrl;
      link.download = `${invoice.invoiceNumber}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(blobUrl);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setDownloadingPdf(false);
    }
  };

  return (
    <div className="space-y-6">
      {createdInvoice && (
        <div className="bg-emerald-50 border border-emerald-200 rounded-xl p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div className="flex items-start gap-3">
            <CheckCircle2 className="w-5 h-5 text-emerald-700 shrink-0 mt-0.5" aria-hidden="true" />
            <div>
              <p className="text-sm font-semibold text-emerald-900">
                Invoice {createdInvoice.invoiceNumber} created
              </p>
              <p className="text-xs text-emerald-800 mt-0.5">
                Billed {formatCurrency(createdInvoice.totalAmount)} to {createdInvoice.customerName}. Stock levels updated.
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2.5 shrink-0">
            <button
              type="button"
              disabled={downloadingPdf}
              onClick={() => handleDownloadPdf(createdInvoice)}
              className="inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-medium text-white bg-emerald-700 hover:bg-emerald-800 rounded-lg transition-colors whitespace-nowrap cursor-pointer"
            >
              <Download className="w-3.5 h-3.5" aria-hidden="true" />
              <span>{downloadingPdf ? 'Preparing PDF...' : 'Download PDF'}</span>
            </button>
            <Link
              to="/invoices"
              className="px-3.5 py-2 text-xs font-medium text-emerald-900 bg-white border border-emerald-300 hover:bg-emerald-100 rounded-lg transition-colors whitespace-nowrap"
            >
              View History
            </Link>
          </div>
        </div>
      )}

      {error && (
        <div
          role="alert"
          className="p-4 rounded-xl bg-red-50 border border-red-200 flex items-start gap-2.5 text-sm text-red-700"
        >
          <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
          <span>{error}</span>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Left: Product Picker */}
        <section className="lg:col-span-5 bg-white border border-slate-200 rounded-xl overflow-hidden">
          <div className="p-4 border-b border-slate-200 space-y-3">
            <h2 className="text-base font-semibold text-[#0F172A]">Catalog Items</h2>
            <div className="relative">
              <Search
                className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
                aria-hidden="true"
              />
              <input
                type="text"
                value={catalogSearch}
                onChange={(e) => setCatalogSearch(e.target.value)}
                placeholder="Filter catalog by SKU or name..."
                className="w-full pl-9 pr-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0F172A]"
              />
            </div>
          </div>

          <div className="max-h-[520px] overflow-y-auto divide-y divide-slate-100">
            {loadingProducts ? (
              <div className="p-5 space-y-3">
                <div className="h-12 bg-slate-100 rounded animate-pulse" />
                <div className="h-12 bg-slate-100 rounded animate-pulse" />
                <div className="h-12 bg-slate-100 rounded animate-pulse" />
              </div>
            ) : filteredCatalog.length === 0 ? (
              <div className="p-8 text-center text-sm text-slate-500">
                No matching products available.
              </div>
            ) : (
              filteredCatalog.map((product) => {
                const inCartQty =
                  cart.find((c) => c.product.id === product.id)?.quantity ?? 0;
                const outOfStock = product.stock <= 0;
                return (
                  <div
                    key={product.id}
                    className="p-4 flex items-center justify-between gap-3 hover:bg-slate-50"
                  >
                    <div className="min-w-0">
                      <p className="text-sm font-medium text-[#0F172A] truncate">
                        {product.name}
                      </p>
                      <p className="text-xs text-slate-500 mt-0.5 font-mono tabular-nums">
                        {product.sku} · {formatCurrency(product.price)} · Stock: {product.stock}
                      </p>
                    </div>
                    <button
                      type="button"
                      disabled={outOfStock}
                      onClick={() => addProductToCart(product)}
                      className="inline-flex items-center gap-1 px-3 py-1.5 text-xs font-medium text-white bg-[#0F172A] hover:bg-slate-800 disabled:bg-slate-200 disabled:text-slate-500 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer disabled:cursor-not-allowed"
                    >
                      <Plus className="w-3.5 h-3.5" aria-hidden="true" />
                      <span>{inCartQty > 0 ? `Add (${inCartQty})` : 'Add'}</span>
                    </button>
                  </div>
                );
              })
            )}
          </div>
        </section>

        {/* Right: Invoice Builder & Live Summary */}
        <form
          onSubmit={handleSubmitInvoice}
          className="lg:col-span-7 bg-white border border-slate-200 rounded-xl p-6 space-y-6"
        >
          <div>
            <h2 className="text-base font-semibold text-[#0F172A]">Invoice Details</h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Stock is locked and deducted atomically when the invoice is finalized.
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div className="sm:col-span-1">
              <label htmlFor="customer-name" className="block text-xs font-medium text-slate-700 mb-1">
                Customer Name
              </label>
              <input
                id="customer-name"
                type="text"
                required
                maxLength={150}
                value={customerName}
                onChange={(e) => setCustomerName(e.target.value)}
                placeholder="e.g. Horizon Cafe"
                className="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0F172A]"
              />
            </div>

            <div>
              <label htmlFor="discount-pct" className="block text-xs font-medium text-slate-700 mb-1">
                Discount (%)
              </label>
              <input
                id="discount-pct"
                type="number"
                min="0"
                max="100"
                step="0.01"
                value={discountPercent}
                onChange={(e) => setDiscountPercent(e.target.value)}
                className="w-full px-3 py-2 text-sm font-mono tabular-nums border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0F172A]"
              />
            </div>

            <div>
              <label htmlFor="tax-pct" className="block text-xs font-medium text-slate-700 mb-1">
                Tax (%)
              </label>
              <input
                id="tax-pct"
                type="number"
                min="0"
                max="100"
                step="0.01"
                value={taxPercent}
                onChange={(e) => setTaxPercent(e.target.value)}
                className="w-full px-3 py-2 text-sm font-mono tabular-nums border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0F172A]"
              />
            </div>
          </div>

          {/* Line Items */}
          <div className="border border-slate-200 rounded-lg overflow-hidden">
            {cart.length === 0 ? (
              <div className="p-8 text-center text-sm text-slate-500">
                Select products from the catalog panel to add line items.
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 bg-slate-50 text-xs font-medium text-slate-500">
                      <th className="py-2.5 px-3">Item</th>
                      <th className="py-2.5 px-3 text-right">Unit Price</th>
                      <th className="py-2.5 px-3 text-center">Qty</th>
                      <th className="py-2.5 px-3 text-right">Line Total</th>
                      <th className="py-2.5 px-3 text-right">Remove</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-sm">
                    {cart.map((line) => {
                      const lineTotal = roundMoney(
                        Number(line.product.price) * line.quantity
                      );
                      const exceedsStock = line.quantity > line.product.stock;
                      return (
                        <tr key={line.product.id}>
                          <td className="py-2.5 px-3">
                            <p className="font-medium text-[#0F172A]">{line.product.name}</p>
                            <p className="text-xs text-slate-500 font-mono">
                              {line.product.sku} · Available: {line.product.stock}
                            </p>
                            {exceedsStock && (
                              <p className="text-xs text-red-600 mt-0.5">
                                Exceeds available stock
                              </p>
                            )}
                          </td>
                          <td className="py-2.5 px-3 text-right font-mono tabular-nums text-slate-700">
                            {formatCurrency(line.product.price)}
                          </td>
                          <td className="py-2.5 px-3">
                            <div className="inline-flex items-center justify-center gap-1 border border-slate-300 rounded-md">
                              <button
                                type="button"
                                onClick={() =>
                                  updateLineQuantity(line.product.id, line.quantity - 1)
                                }
                                className="p-1.5 text-slate-600 hover:bg-slate-100 cursor-pointer"
                                aria-label={`Decrease quantity of ${line.product.name}`}
                              >
                                <Minus className="w-3 h-3" />
                              </button>
                              <input
                                type="number"
                                min={1}
                                value={line.quantity}
                                onChange={(e) =>
                                  updateLineQuantity(
                                    line.product.id,
                                    Math.max(1, parseInt(e.target.value, 10) || 1)
                                  )
                                }
                                className="w-12 text-center text-xs font-mono tabular-nums py-1 focus:outline-none"
                                aria-label={`Quantity of ${line.product.name}`}
                              />
                              <button
                                type="button"
                                onClick={() =>
                                  updateLineQuantity(line.product.id, line.quantity + 1)
                                }
                                className="p-1.5 text-slate-600 hover:bg-slate-100 cursor-pointer"
                                aria-label={`Increase quantity of ${line.product.name}`}
                              >
                                <Plus className="w-3 h-3" />
                              </button>
                            </div>
                          </td>
                          <td className="py-2.5 px-3 text-right font-mono tabular-nums font-medium text-[#0F172A]">
                            {formatCurrency(lineTotal)}
                          </td>
                          <td className="py-2.5 px-3 text-right">
                            <button
                              type="button"
                              onClick={() => removeLine(line.product.id)}
                              className="p-1.5 text-slate-400 hover:text-red-600 rounded-md cursor-pointer"
                              aria-label={`Remove ${line.product.name}`}
                            >
                              <Trash2 className="w-4 h-4" />
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Live Financial Summary */}
          <div className="border-t border-slate-200 pt-4 space-y-2 text-sm">
            <div className="flex justify-between text-slate-600">
              <span>Subtotal</span>
              <span className="font-mono tabular-nums">{formatCurrency(totals.subtotal)}</span>
            </div>
            <div className="flex justify-between text-slate-600">
              <span>Discount ({parsedDiscount}%)</span>
              <span className="font-mono tabular-nums">
                -{formatCurrency(totals.discountAmount)}
              </span>
            </div>
            <div className="flex justify-between text-slate-600">
              <span>Tax ({parsedTax}%)</span>
              <span className="font-mono tabular-nums">{formatCurrency(totals.taxAmount)}</span>
            </div>
            <div className="flex justify-between pt-2 border-t border-slate-200 text-base font-semibold text-[#0F172A]">
              <span>Grand Total</span>
              <span className="font-mono tabular-nums">{formatCurrency(totals.grandTotal)}</span>
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={submitting || cart.length === 0}
              className="inline-flex items-center justify-center gap-2 px-6 py-2.5 text-sm font-medium text-white bg-[#0F172A] hover:bg-slate-800 disabled:opacity-50 rounded-lg transition-colors cursor-pointer whitespace-nowrap"
            >
              {submitting && <Loader2 className="w-4 h-4 animate-spin" aria-hidden="true" />}
              <span>Finalize & Create Invoice</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
