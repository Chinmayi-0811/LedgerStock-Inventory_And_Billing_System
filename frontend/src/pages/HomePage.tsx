import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Package } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function HomePage() {
  const { isAuthenticated } = useAuth();
  const [heroImgFailed, setHeroImgFailed] = useState(false);

  const primaryCtaTo = isAuthenticated ? '/dashboard' : '/login';
  const primaryCtaLabel = isAuthenticated ? 'Open Dashboard' : 'Open Workspace';

  return (
    <div className="min-h-screen bg-[#F8FAFC] text-[#0F172A] flex flex-col">
      {/* Top Bar: 3-zone contract */}
      <header className="bg-white border-b border-slate-200 shrink-0">
        <div className="max-w-7xl mx-auto px-4 sm:px-8 h-16 flex items-center justify-between gap-8">
          <Link
            to="/"
            className="font-display text-lg font-extrabold tracking-tight text-[#0F172A] whitespace-nowrap shrink-0"
          >
            LedgerStock
          </Link>

          <nav className="hidden md:flex items-center gap-7 text-sm font-medium text-slate-600">
            <Link
              to="/dashboard"
              className="hover:text-[#0F172A] hover:underline underline-offset-4 transition-colors whitespace-nowrap shrink-0"
            >
              Dashboard
            </Link>
            <Link
              to="/products"
              className="hover:text-[#0F172A] hover:underline underline-offset-4 transition-colors whitespace-nowrap shrink-0"
            >
              Products
            </Link>
            <Link
              to="/invoices"
              className="hover:text-[#0F172A] hover:underline underline-offset-4 transition-colors whitespace-nowrap shrink-0"
            >
              Invoices
            </Link>
            <Link
              to="/login"
              className="hover:text-[#0F172A] hover:underline underline-offset-4 transition-colors whitespace-nowrap shrink-0"
            >
              Sign In
            </Link>
          </nav>

          <div className="flex items-center shrink-0">
            <Link
              to={primaryCtaTo}
              className="inline-flex items-center gap-2 px-4 py-2 text-sm font-semibold text-white bg-[#1D4ED8] hover:bg-[#1E40AF] rounded-lg transition-colors whitespace-nowrap shrink-0"
            >
              <span>{primaryCtaLabel}</span>
              <ArrowRight className="w-4 h-4 shrink-0" aria-hidden="true" />
            </Link>
          </div>
        </div>
      </header>

      {/* Single-Screen Hero + Core Capabilities */}
      <main className="flex-1 flex items-center">
        <div className="max-w-7xl w-full mx-auto px-4 sm:px-8 py-10 lg:py-12">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-12 items-stretch">
            {/* Left Column */}
            <div className="lg:col-span-6 flex flex-col justify-between space-y-8">
              <div>
                <p className="text-xs font-medium text-slate-500">
                  Inventory Control · Transactional Billing · OpenPDF Receipts
                </p>
                <h1 className="mt-3 text-3xl sm:text-4xl lg:text-[2.75rem] font-extrabold tracking-tight text-[#0F172A] leading-[1.1] text-balance">
                  Precision inventory and billing for small businesses.
                </h1>
                <p className="mt-4 text-sm sm:text-base text-slate-600 leading-relaxed max-w-lg">
                  Manage SKUs and low-stock alerts, issue deadlock-safe invoices with exact discount and tax math, track daily revenue, and export printable PDFs.
                </p>

                <div className="mt-6 flex flex-wrap items-center gap-4">
                  <Link
                    to={primaryCtaTo}
                    className="inline-flex items-center gap-2 px-5 py-2.5 text-sm font-semibold text-white bg-[#1D4ED8] hover:bg-[#1E40AF] rounded-lg shadow-sm transition-colors whitespace-nowrap shrink-0"
                  >
                    <span>{isAuthenticated ? 'Go to Dashboard' : 'Sign In to Workspace'}</span>
                    <ArrowRight className="w-4 h-4 shrink-0" aria-hidden="true" />
                  </Link>

                  {!isAuthenticated && (
                    <Link
                      to="/login?mode=register"
                      className="inline-flex items-center px-4 py-2.5 text-sm font-semibold text-[#0F172A] bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors whitespace-nowrap shrink-0"
                    >
                      Register Staff
                    </Link>
                  )}
                </div>
              </div>

              {/* Compact 2x2 Capability Grid */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 pt-6 border-t border-slate-200">
                <div className="bg-white border border-slate-200 rounded-lg p-3.5">
                  <p className="text-xs font-mono text-[#1D4ED8]">01 · Catalog</p>
                  <p className="mt-1 text-sm font-semibold text-[#0F172A]">SKU &amp; Low-Stock Alerts</p>
                  <p className="mt-0.5 text-xs text-slate-500">Admin CRUD, unique SKU checks, reorder warnings.</p>
                </div>
                <div className="bg-white border border-slate-200 rounded-lg p-3.5">
                  <p className="text-xs font-mono text-[#1D4ED8]">02 · Billing</p>
                  <p className="mt-1 text-sm font-semibold text-[#0F172A]">Atomic Invoices</p>
                  <p className="mt-0.5 text-xs text-slate-500">Sorted row locks &amp; BigDecimal discount/tax math.</p>
                </div>
                <div className="bg-white border border-slate-200 rounded-lg p-3.5">
                  <p className="text-xs font-mono text-[#1D4ED8]">03 · Security</p>
                  <p className="mt-1 text-sm font-semibold text-[#0F172A]">JWT Role Separation</p>
                  <p className="mt-0.5 text-xs text-slate-500">BCrypt auth with Admin &amp; Staff permissions.</p>
                </div>
                <div className="bg-white border border-slate-200 rounded-lg p-3.5">
                  <p className="text-xs font-mono text-[#1D4ED8]">04 · Reports</p>
                  <p className="mt-1 text-sm font-semibold text-[#0F172A]">Analytics &amp; PDF Export</p>
                  <p className="mt-0.5 text-xs text-slate-500">Daily sales charts, top SKUs &amp; A4 OpenPDFs.</p>
                </div>
              </div>
            </div>

            {/* Right Column */}
            <div className="lg:col-span-6 flex flex-col">
              <div className="flex-1 min-h-[280px] rounded-xl border border-slate-200 bg-white overflow-hidden shadow-[0_8px_30px_rgb(15,23,42,0.06)] flex flex-col">
                <div className="flex-1 overflow-hidden bg-slate-100">
                  {heroImgFailed ? (
                    <div className="w-full h-full min-h-[280px] flex flex-col items-center justify-center p-8 text-center">
                      <Package className="w-10 h-10 text-slate-400 mb-3" aria-hidden="true" />
                      <p className="text-sm font-semibold text-[#0F172A]">
                        LedgerStock Inventory &amp; Billing
                      </p>
                    </div>
                  ) : (
                    <img
                      src="/src/assets/images/hero_inventory_warehouse_1797343618008.jpg"
                      alt="Small business fulfillment room with organized shelving and billing workstation"
                      referrerPolicy="no-referrer"
                      onError={() => setHeroImgFailed(true)}
                      className="w-full h-full object-cover"
                    />
                  )}
                </div>
                <div className="px-5 py-3 bg-[#0B1120] text-white flex items-center justify-between gap-4 text-xs">
                  <span className="font-medium">Spring Boot 3.3 · Security JWT · React</span>
                  <span className="font-mono text-slate-300">MySQL / H2 · Docker</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>

      {/* Quiet Compact Footer */}
      <footer className="bg-white border-t border-slate-200 shrink-0">
        <div className="max-w-7xl mx-auto px-4 sm:px-8 py-4 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 text-xs text-slate-500">
          <span className="font-display font-bold text-[#0F172A]">LedgerStock</span>
          <span>Inventory &amp; Billing System</span>
        </div>
      </footer>
    </div>
  );
}
