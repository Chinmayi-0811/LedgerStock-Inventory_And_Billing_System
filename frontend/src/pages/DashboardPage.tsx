import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, AlertTriangle, ArrowUpRight, RefreshCw } from 'lucide-react';
import { apiClient, extractApiError } from '../api/client';
import type { DailySales, Product, SalesReport } from '../types/api';
import { formatCurrency, formatShortDate } from '../utils/format';

function isoDateDaysAgo(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() - days);
  return d.toISOString().slice(0, 10);
}

export function DashboardPage() {
  const [fromDate, setFromDate] = useState(() => isoDateDaysAgo(29));
  const [toDate, setToDate] = useState(() => isoDateDaysAgo(0));
  const [report, setReport] = useState<SalesReport | null>(null);
  const [lowStockProducts, setLowStockProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [hoveredBar, setHoveredBar] = useState<DailySales | null>(null);

  const loadDashboard = useCallback(async (from: string, to: string) => {
    setLoading(true);
    setError(null);
    try {
      const [reportRes, lowStockRes] = await Promise.all([
        apiClient.get<SalesReport>('/reports/sales', {
          params: { from, to },
        }),
        apiClient.get<Product[]>('/products/low-stock'),
      ]);
      setReport(reportRes.data && typeof reportRes.data === 'object' ? reportRes.data : null);
      setLowStockProducts(Array.isArray(lowStockRes.data) ? lowStockRes.data : []);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard(fromDate, toDate);
  }, [loadDashboard]);

  const handleApplyRange = (e: React.FormEvent) => {
    e.preventDefault();
    loadDashboard(fromDate, toDate);
  };

  const applyPreset = (days: number) => {
    const nextFrom = isoDateDaysAgo(days);
    const nextTo = isoDateDaysAgo(0);
    setFromDate(nextFrom);
    setToDate(nextTo);
    loadDashboard(nextFrom, nextTo);
  };

  const dailyTotals = report?.dailyTotals ?? [];
  const maxRevenue = dailyTotals.reduce(
    (max, item) => Math.max(max, Number(item.revenue) || 0),
    0
  );

  return (
    <div className="space-y-6">
      {/* Toolbar: Date Range Controls */}
      <div className="bg-white border border-slate-200 rounded-xl p-4 flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div className="flex items-center gap-1 p-1 bg-slate-100 rounded-lg w-fit">
          <button
            type="button"
            onClick={() => applyPreset(6)}
            className="px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-white rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            Last 7 Days
          </button>
          <button
            type="button"
            onClick={() => applyPreset(29)}
            className="px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-white rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            Last 30 Days
          </button>
        </div>

        <form onSubmit={handleApplyRange} className="flex flex-wrap items-center gap-3">
          <div className="flex items-center gap-2">
            <label htmlFor="from-date" className="text-xs font-medium text-slate-600">
              From
            </label>
            <input
              id="from-date"
              type="date"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
              className="px-3 py-1.5 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:ring-2 focus:ring-[#0F172A]"
            />
          </div>
          <div className="flex items-center gap-2">
            <label htmlFor="to-date" className="text-xs font-medium text-slate-600">
              To
            </label>
            <input
              id="to-date"
              type="date"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
              className="px-3 py-1.5 text-sm border border-slate-300 rounded-lg bg-white focus:outline-none focus:ring-2 focus:ring-[#0F172A]"
            />
          </div>
          <button
            type="submit"
            disabled={loading}
            className="inline-flex items-center gap-1.5 px-4 py-1.5 text-sm font-medium text-white bg-[#0F172A] hover:bg-slate-800 disabled:opacity-60 rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} aria-hidden="true" />
            <span>Apply</span>
          </button>
        </form>
      </div>

      {error && (
        <div
          role="alert"
          className="p-4 rounded-xl bg-red-50 border border-red-200 flex items-center justify-between gap-4 text-sm text-red-700"
        >
          <div className="flex items-center gap-2.5">
            <AlertCircle className="w-4 h-4 shrink-0" aria-hidden="true" />
            <span>{error}</span>
          </div>
          <button
            type="button"
            onClick={() => loadDashboard(fromDate, toDate)}
            className="px-3 py-1.5 text-xs font-medium bg-white border border-red-200 rounded-lg hover:bg-red-100 whitespace-nowrap shrink-0 cursor-pointer"
          >
            Retry
          </button>
        </div>
      )}

      {/* 4-Column KPI Strip */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white border border-slate-200 rounded-xl p-5">
          <p className="text-xs font-medium text-slate-500">Total Revenue</p>
          {loading ? (
            <div className="h-8 w-32 bg-slate-100 rounded mt-2 animate-pulse" />
          ) : (
            <p className="mt-2 text-2xl font-semibold text-[#0F172A] font-mono tabular-nums">
              {formatCurrency(report?.totalRevenue)}
            </p>
          )}
          <p className="mt-1 text-xs text-slate-400">
            {fromDate} to {toDate}
          </p>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5">
          <p className="text-xs font-medium text-slate-500">Invoices Issued</p>
          {loading ? (
            <div className="h-8 w-20 bg-slate-100 rounded mt-2 animate-pulse" />
          ) : (
            <p className="mt-2 text-2xl font-semibold text-[#0F172A] font-mono tabular-nums">
              {report?.totalInvoices ?? 0}
            </p>
          )}
          <p className="mt-1 text-xs text-slate-400">Completed orders</p>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5">
          <p className="text-xs font-medium text-slate-500">Units Sold</p>
          {loading ? (
            <div className="h-8 w-20 bg-slate-100 rounded mt-2 animate-pulse" />
          ) : (
            <p className="mt-2 text-2xl font-semibold text-[#0F172A] font-mono tabular-nums">
              {report?.totalItemsSold ?? 0}
            </p>
          )}
          <p className="mt-1 text-xs text-slate-400">Across all SKUs</p>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5">
          <p className="text-xs font-medium text-slate-500">Low-Stock Alerts</p>
          {loading ? (
            <div className="h-8 w-16 bg-slate-100 rounded mt-2 animate-pulse" />
          ) : (
            <p
              className={`mt-2 text-2xl font-semibold font-mono tabular-nums ${
                lowStockProducts.length > 0 ? 'text-amber-600' : 'text-emerald-600'
              }`}
            >
              {lowStockProducts.length}
            </p>
          )}
          <p className="mt-1 text-xs text-slate-400">
            {lowStockProducts.length > 0 ? 'Items at or below threshold' : 'All stock healthy'}
          </p>
        </div>
      </div>

      {/* Daily Sales Chart */}
      <section className="bg-white border border-slate-200 rounded-xl p-6">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 mb-6">
          <div>
            <h2 className="text-base font-semibold text-[#0F172A]">Daily Sales Revenue</h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Aggregated invoice totals per day for the selected date range
            </p>
          </div>
          {hoveredBar && (
            <div className="text-xs font-mono tabular-nums text-slate-700 bg-slate-100 px-3 py-1.5 rounded-lg">
              {hoveredBar.date} · {hoveredBar.invoiceCount} invoice(s) · {formatCurrency(hoveredBar.revenue)}
            </div>
          )}
        </div>

        {loading ? (
          <div className="h-60 bg-slate-50 rounded-lg animate-pulse" />
        ) : dailyTotals.length === 0 ? (
          <div className="h-56 border border-dashed border-slate-200 rounded-lg flex flex-col items-center justify-center text-center p-6">
            <p className="text-sm font-medium text-slate-700">No sales recorded in this period</p>
            <p className="text-xs text-slate-500 mt-1">
              Create your first customer invoice to populate daily revenue trends.
            </p>
            <Link
              to="/invoices/new"
              className="mt-4 inline-flex items-center gap-1.5 px-4 py-2 text-xs font-medium text-white bg-[#0F172A] hover:bg-slate-800 rounded-lg transition-colors whitespace-nowrap"
            >
              <span>Create First Invoice</span>
              <ArrowUpRight className="w-3.5 h-3.5" aria-hidden="true" />
            </Link>
          </div>
        ) : (
          <div className="w-full overflow-x-auto">
            <div className="min-w-[520px] h-64 flex items-end gap-2 pt-6 pb-2 px-2 border-b border-slate-200">
              {dailyTotals.map((day) => {
                const value = Number(day.revenue) || 0;
                const heightPct = maxRevenue > 0 ? Math.max((value / maxRevenue) * 100, 4) : 4;
                return (
                  <div
                    key={day.date}
                    onMouseEnter={() => setHoveredBar(day)}
                    onMouseLeave={() => setHoveredBar(null)}
                    className="flex-1 h-full flex flex-col items-center justify-end group cursor-pointer"
                  >
                    <span className="text-[11px] font-mono tabular-nums text-slate-500 opacity-0 group-hover:opacity-100 transition-opacity mb-1">
                      {formatCurrency(value)}
                    </span>
                    <div
                      style={{ height: `${heightPct}%` }}
                      className="w-full max-w-[44px] bg-[#0F172A] group-hover:bg-blue-600 rounded-t-md transition-colors"
                      title={`${day.date}: ${formatCurrency(value)} (${day.invoiceCount} invoices)`}
                    />
                    <span className="mt-2 text-[11px] text-slate-500 whitespace-nowrap">
                      {formatShortDate(day.date)}
                    </span>
                  </div>
                );
              })}
            </div>
          </div>
        )}
      </section>

      {/* Bottom 2-Column Data Grid: Low-Stock Alerts & Top-Selling Products */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Low-Stock Alerts */}
        <section className="bg-white border border-slate-200 rounded-xl overflow-hidden">
          <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between gap-4">
            <div>
              <h2 className="text-base font-semibold text-[#0F172A]">Low-Stock Alerts</h2>
              <p className="text-xs text-slate-500 mt-0.5">
                Products at or below their reorder threshold
              </p>
            </div>
            <Link
              to="/products"
              className="text-xs font-medium text-slate-700 hover:text-[#0F172A] underline underline-offset-4 whitespace-nowrap shrink-0"
            >
              View All Products
            </Link>
          </div>

          {loading ? (
            <div className="p-6 space-y-3">
              <div className="h-9 bg-slate-100 rounded animate-pulse" />
              <div className="h-9 bg-slate-100 rounded animate-pulse" />
            </div>
          ) : lowStockProducts.length === 0 ? (
            <div className="p-8 text-center">
              <p className="text-sm font-medium text-slate-700">No low-stock alerts</p>
              <p className="text-xs text-slate-500 mt-1">
                All catalog items currently have stock above their configured threshold.
              </p>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 text-xs font-medium text-slate-500 bg-slate-50">
                    <th className="py-2.5 px-4">SKU</th>
                    <th className="py-2.5 px-4">Product</th>
                    <th className="py-2.5 px-4 text-right">Stock</th>
                    <th className="py-2.5 px-4 text-right">Threshold</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 text-sm">
                  {lowStockProducts.map((p) => (
                    <tr key={p.id} className="hover:bg-slate-50">
                      <td className="py-2.5 px-4 font-mono text-xs text-slate-600">{p.sku}</td>
                      <td className="py-2.5 px-4 font-medium text-[#0F172A]">
                        <div className="flex items-center gap-1.5">
                          <AlertTriangle
                            className={`w-3.5 h-3.5 shrink-0 ${
                              p.stock === 0 ? 'text-red-600' : 'text-amber-600'
                            }`}
                            aria-hidden="true"
                          />
                          <span className="truncate max-w-[180px]">{p.name}</span>
                        </div>
                      </td>
                      <td
                        className={`py-2.5 px-4 text-right font-mono tabular-nums font-semibold ${
                          p.stock === 0 ? 'text-red-600' : 'text-amber-600'
                        }`}
                      >
                        {p.stock}
                      </td>
                      <td className="py-2.5 px-4 text-right font-mono tabular-nums text-slate-500">
                        {p.lowStockThreshold}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        {/* Top-Selling Products */}
        <section className="bg-white border border-slate-200 rounded-xl overflow-hidden">
          <div className="px-6 py-4 border-b border-slate-200">
            <h2 className="text-base font-semibold text-[#0F172A]">Top-Selling Products</h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Highest-grossing items during the selected date range
            </p>
          </div>

          {loading ? (
            <div className="p-6 space-y-3">
              <div className="h-9 bg-slate-100 rounded animate-pulse" />
              <div className="h-9 bg-slate-100 rounded animate-pulse" />
            </div>
          ) : !report || report.topProducts.length === 0 ? (
            <div className="p-8 text-center">
              <p className="text-sm font-medium text-slate-700">No product sales yet</p>
              <p className="text-xs text-slate-500 mt-1">
                Top-selling SKUs will appear here once invoices are billed.
              </p>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 text-xs font-medium text-slate-500 bg-slate-50">
                    <th className="py-2.5 px-4">SKU</th>
                    <th className="py-2.5 px-4">Product</th>
                    <th className="py-2.5 px-4 text-right">Sold</th>
                    <th className="py-2.5 px-4 text-right">Revenue</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 text-sm">
                  {report.topProducts.map((tp) => (
                    <tr key={`${tp.productId}-${tp.sku}`} className="hover:bg-slate-50">
                      <td className="py-2.5 px-4 font-mono text-xs text-slate-600">{tp.sku}</td>
                      <td className="py-2.5 px-4 font-medium text-[#0F172A] truncate max-w-[180px]">
                        {tp.productName}
                      </td>
                      <td className="py-2.5 px-4 text-right font-mono tabular-nums text-slate-700">
                        {tp.quantitySold}
                      </td>
                      <td className="py-2.5 px-4 text-right font-mono tabular-nums font-medium text-[#0F172A]">
                        {formatCurrency(tp.revenue)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
