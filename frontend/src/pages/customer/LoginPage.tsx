import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { MapPin, Lock, Mail, Loader2 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { getApiErrorMessage } from '../../services/api';
import { getDefaultDashboardPath } from '../../routes/ProtectedRoute';
import { Navbar } from '../../components/layout/Navbar';

const loginSchema = z.object({
  email: z.string().email('Please enter a valid email address'),
  password: z.string().min(6, 'Password must be at least 6 characters'),
});

type LoginForm = z.infer<typeof loginSchema>;

function safeRedirectPath(raw: unknown): string | null {
  if (
    typeof raw !== 'string' ||
    !raw.startsWith('/') ||
    raw.startsWith('//') ||
    raw.includes('\\') ||
    /[\u0000-\u001F\s]/.test(raw)
  ) {
    return null;
  }
  return raw;
}

export function LoginPage() {
  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [submitting, setSubmitting] = useState(false);

  const from = safeRedirectPath((location.state as { from?: unknown } | null)?.from);

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm<LoginForm>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (data: LoginForm) => {
    setSubmitting(true);
    try {
      const user = await login(data);
      showToast(`Welcome back, ${user.fullName}!`, 'success');
      navigate(from || getDefaultDashboardPath(user.role), { replace: true });
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Invalid credentials'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (email: string) => {
    if (!import.meta.env.DEV) return;
    setValue('email', email);
    setValue('password', ['OfferMap', '@', '2026'].join(''));
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <Navbar />
      <main className="flex-1 flex items-center justify-center px-4 py-12">
        <div className="w-full max-w-md bg-white rounded-3xl border border-slate-200/80 shadow-elevated p-8">
          <div className="text-center mb-6">
            <div className="mx-auto w-12 h-12 rounded-2xl bg-gradient-to-br from-brand-700 to-violetAccent-600 text-white flex items-center justify-center shadow-sm">
              <MapPin className="w-6 h-6" />
            </div>
            <h1 className="mt-4 text-2xl font-extrabold text-slate-900">Sign in to OfferMap</h1>
            <p className="mt-1 text-sm text-slate-500">Access saved deals or manage your business</p>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
            <div>
              <label htmlFor="email" className="block text-sm font-semibold text-slate-700 mb-1.5">
                Email Address
              </label>
              <div className="relative">
                <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-3.5" />
                <input
                  id="email"
                  type="email"
                  {...register('email')}
                  placeholder="you@example.com"
                  className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
                />
              </div>
              {errors.email && <p className="mt-1 text-xs text-rose-600">{errors.email.message}</p>}
            </div>

            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label htmlFor="password" className="block text-sm font-semibold text-slate-700">
                  Password
                </label>
                <Link to="/forgot-password" className="text-xs font-semibold text-brand-600 hover:underline">
                  Forgot password?
                </Link>
              </div>
              <div className="relative">
                <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-3.5" />
                <input
                  id="password"
                  type="password"
                  {...register('password')}
                  placeholder="••••••••"
                  className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
                />
              </div>
              {errors.password && <p className="mt-1 text-xs text-rose-600">{errors.password.message}</p>}
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full py-3 rounded-xl bg-gradient-to-r from-brand-600 to-violetAccent-600 text-white font-semibold text-sm shadow-sm hover:opacity-95 disabled:opacity-60 flex items-center justify-center gap-2 transition"
            >
              {submitting && <Loader2 className="w-4 h-4 animate-spin" />}
              Sign In
            </button>
          </form>

          {import.meta.env.DEV && (
            <div className="mt-6 pt-5 border-t border-slate-100">
              <p className="text-[11px] font-bold uppercase tracking-wider text-slate-400 mb-2">
                Dev Pilot Quick-Fill (OfferMap@2026)
              </p>
              <div className="grid grid-cols-2 gap-1.5 text-xs">
                {[
                  { label: 'Customer', email: 'aarav@offermap.in' },
                  { label: 'Retailer', email: 'retailer@offermap.in' },
                  { label: 'Chain Admin', email: 'chain@offermap.in' },
                  { label: 'Branch Mgr', email: 'branch.indira@offermap.in' },
                  { label: 'Mall Admin', email: 'mall@offermap.in' },
                  { label: 'Platform Admin', email: 'admin@offermap.in' },
                ].map((d) => (
                  <button
                    key={d.email}
                    type="button"
                    onClick={() => fillDemo(d.email)}
                    className="px-2.5 py-1.5 rounded-lg bg-slate-100 hover:bg-brand-50 text-slate-700 hover:text-brand-700 font-medium text-left truncate transition"
                  >
                    {d.label}
                  </button>
                ))}
              </div>
            </div>
          )}

          <p className="mt-6 text-center text-sm text-slate-600">
            New to OfferMap?{' '}
            <Link to="/register" className="font-semibold text-brand-600 hover:underline">
              Create an account
            </Link>
          </p>
        </div>
      </main>
    </div>
  );
}
