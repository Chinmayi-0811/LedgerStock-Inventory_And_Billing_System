import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { AlertCircle, ArrowLeft, ArrowRight, Loader2, Lock, ShieldCheck, UserPlus } from 'lucide-react';
import { apiClient, extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import type { BootstrapStatus } from '../types/api';

type AuthMode = 'login' | 'register' | 'bootstrap';

export function LoginPage() {
  const { isAuthenticated, login, registerStaff, bootstrapAdmin } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const initialMode: AuthMode =
    searchParams.get('mode') === 'register' ? 'register' : 'login';

  const [mode, setMode] = useState<AuthMode>(initialMode);
  const [bootstrapStatus, setBootstrapStatus] = useState<BootstrapStatus | null>(null);
  const [username, setUsername] = useState('');
  const [fullName, setFullName] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (isAuthenticated) {
      navigate('/dashboard', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  useEffect(() => {
    let mounted = true;
    apiClient
      .get<BootstrapStatus>('/auth/bootstrap/status')
      .then((res) => {
        if (!mounted) return;
        const data = res.data;
        if (data && typeof data === 'object' && 'adminExists' in data) {
          setBootstrapStatus(data);
          if (!data.adminExists && !data.envConfigured && searchParams.get('mode') !== 'register') {
            setMode('bootstrap');
          }
        }
      })
      .catch(() => {
        // Backend may not be running in static preview; keep login form active
      });
    return () => {
      mounted = false;
    };
  }, [searchParams]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);

    try {
      if (mode === 'login') {
        await login(username.trim(), password);
      } else if (mode === 'register') {
        await registerStaff(username.trim(), fullName.trim(), password);
      } else {
        await bootstrapAdmin(username.trim(), fullName.trim(), password);
      }
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const switchMode = (nextMode: AuthMode) => {
    setMode(nextMode);
    setError(null);
  };

  const needsBootstrap = bootstrapStatus && !bootstrapStatus.adminExists;

  return (
    <div className="min-h-screen bg-[#F8FAFC] flex items-center justify-center p-4 sm:p-8">
      <div className="w-full max-w-5xl grid grid-cols-1 lg:grid-cols-12 bg-white border border-slate-200 rounded-xl overflow-hidden">
        {/* Left Informational Panel */}
        <div className="lg:col-span-5 bg-[#0F172A] text-white p-8 sm:p-10 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between gap-4">
              <Link to="/" className="text-xl font-bold tracking-tight hover:text-slate-200 transition-colors">
                LedgerStock
              </Link>
              <Link
                to="/"
                className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-300 hover:text-white transition-colors whitespace-nowrap"
              >
                <ArrowLeft className="w-3.5 h-3.5" aria-hidden="true" />
                <span>Home</span>
              </Link>
            </div>
            <h1 className="mt-8 text-2xl sm:text-3xl font-semibold tracking-tight leading-snug text-balance">
              Inventory control and billing for growing businesses.
            </h1>
            <p className="mt-4 text-sm text-slate-300 leading-relaxed">
              Manage SKU stock levels, issue deadlock-safe transactional invoices, track daily sales, and download PDF receipts.
            </p>
          </div>

          <div className="mt-10 pt-6 border-t border-slate-800 space-y-3 text-xs text-slate-300">
            <div className="flex items-start gap-2.5">
              <ShieldCheck className="w-4 h-4 text-slate-400 shrink-0 mt-0.5" aria-hidden="true" />
              <span>Role-based access for Administrators and Staff cashiers</span>
            </div>
            <div className="flex items-start gap-2.5">
              <Lock className="w-4 h-4 text-slate-400 shrink-0 mt-0.5" aria-hidden="true" />
              <span>Stateless JWT authentication with BCrypt password hashing</span>
            </div>
          </div>
        </div>

        {/* Right Form Panel */}
        <div className="lg:col-span-7 p-8 sm:p-10 flex flex-col justify-center">
          <div className="flex flex-wrap items-center gap-1 p-1 bg-slate-100 rounded-lg w-fit mb-6">
            <button
              type="button"
              onClick={() => switchMode('login')}
              className={`px-3.5 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                mode === 'login'
                  ? 'bg-white text-[#0F172A] shadow-sm'
                  : 'text-slate-600 hover:text-[#0F172A]'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => switchMode('register')}
              className={`px-3.5 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                mode === 'register'
                  ? 'bg-white text-[#0F172A] shadow-sm'
                  : 'text-slate-600 hover:text-[#0F172A]'
              }`}
            >
              Register Staff
            </button>
            {needsBootstrap && (
              <button
                type="button"
                onClick={() => switchMode('bootstrap')}
                className={`px-3.5 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  mode === 'bootstrap'
                    ? 'bg-white text-[#0F172A] shadow-sm'
                    : 'text-slate-600 hover:text-[#0F172A]'
                }`}
              >
                First Admin Setup
              </button>
            )}
          </div>

          <div className="mb-6">
            <h2 className="text-xl font-semibold text-[#0F172A]">
              {mode === 'login' && 'Sign in to your account'}
              {mode === 'register' && 'Create a Staff account'}
              {mode === 'bootstrap' && 'Claim initial Administrator account'}
            </h2>
            <p className="text-sm text-slate-500 mt-1">
              {mode === 'login' && 'Enter your username and password to access the workspace.'}
              {mode === 'register' && 'New public registrations are assigned the Staff role.'}
              {mode === 'bootstrap' && 'No administrator exists yet. Create the primary Admin account to manage products.'}
            </p>
          </div>

          {error && (
            <div
              role="alert"
              className="mb-5 p-3.5 rounded-lg bg-red-50 border border-red-200 flex items-start gap-2.5 text-sm text-red-700"
            >
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" aria-hidden="true" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label htmlFor="username" className="block text-sm font-medium text-slate-700 mb-1.5">
                Username
              </label>
              <input
                id="username"
                type="text"
                required
                minLength={3}
                maxLength={60}
                autoComplete="username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="e.g. admin"
                className="w-full px-3.5 py-2.5 text-sm bg-white border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0F172A] focus:border-transparent"
              />
            </div>

            {mode !== 'login' && (
              <div>
                <label htmlFor="fullName" className="block text-sm font-medium text-slate-700 mb-1.5">
                  Full Name
                </label>
                <input
                  id="fullName"
                  type="text"
                  required
                  minLength={2}
                  maxLength={120}
                  autoComplete="name"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="e.g. Chinmayi M S"
                  className="w-full px-3.5 py-2.5 text-sm bg-white border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0F172A] focus:border-transparent"
                />
              </div>
            )}

            <div>
              <label htmlFor="password" className="block text-sm font-medium text-slate-700 mb-1.5">
                Password
              </label>
              <input
                id="password"
                type="password"
                required
                minLength={mode === 'login' ? 1 : 6}
                maxLength={100}
                autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder={mode === 'login' ? 'Enter password' : 'Minimum 6 characters'}
                className="w-full px-3.5 py-2.5 text-sm bg-white border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-[#0F172A] focus:border-transparent"
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full mt-2 inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold text-white bg-[#1D4ED8] hover:bg-[#1E40AF] disabled:opacity-60 rounded-lg transition-colors cursor-pointer whitespace-nowrap"
            >
              {submitting ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" aria-hidden="true" />
                  <span>Please wait...</span>
                </>
              ) : (
                <>
                  {mode === 'register' ? (
                    <UserPlus className="w-4 h-4" aria-hidden="true" />
                  ) : (
                    <ArrowRight className="w-4 h-4" aria-hidden="true" />
                  )}
                  <span>
                    {mode === 'login' && 'Sign In'}
                    {mode === 'register' && 'Create Staff Account'}
                    {mode === 'bootstrap' && 'Create Admin Account'}
                  </span>
                </>
              )}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
