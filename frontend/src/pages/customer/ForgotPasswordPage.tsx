import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { authService } from '../../services/authService';
import { useToast } from '../../context/ToastContext';
import { getApiErrorMessage } from '../../services/api';
import { Navbar } from '../../components/layout/Navbar';

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  const { showToast } = useToast();

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await authService.forgotPassword(email);
      setSent(true);
      showToast('Password reset instructions sent if the account exists.', 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <Navbar />
      <main className="flex-1 flex items-center justify-center px-4">
        <div className="w-full max-w-md bg-white rounded-3xl border border-slate-200 p-8 shadow-elevated">
          <h1 className="text-2xl font-extrabold text-slate-900">Reset your password</h1>
          <p className="mt-1 text-sm text-slate-600">
            Enter your account email and we will send a password reset link.
          </p>
          {sent ? (
            <div className="mt-6 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-sm text-emerald-900">
              Check your inbox (or Mailpit at port 8025 in local dev) for the reset link.
            </div>
          ) : (
            <form onSubmit={submit} className="mt-6 space-y-4">
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
              >
                Send Reset Link
              </button>
            </form>
          )}
          <div className="mt-6 text-center">
            <Link to="/login" className="text-sm font-semibold text-brand-600 hover:underline">
              Back to Sign In
            </Link>
          </div>
        </div>
      </main>
    </div>
  );
}

export function ResetPasswordPage() {
  const [params] = useSearchParams();
  const [token, setToken] = useState(params.get('token') || '');
  const [newPassword, setNewPassword] = useState('');
  const [done, setDone] = useState(false);
  const { showToast } = useToast();

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await authService.resetPassword(token, newPassword);
      setDone(true);
      showToast('Password updated! You can now sign in.', 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <Navbar />
      <main className="flex-1 flex items-center justify-center px-4">
        <div className="w-full max-w-md bg-white rounded-3xl border border-slate-200 p-8 shadow-elevated">
          <h1 className="text-2xl font-extrabold text-slate-900">Choose a new password</h1>
          {done ? (
            <div className="mt-6 space-y-4">
              <p className="text-sm text-emerald-700">Your password has been updated.</p>
              <Link
                to="/login"
                className="block text-center py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold"
              >
                Go to Sign In
              </Link>
            </div>
          ) : (
            <form onSubmit={submit} className="mt-6 space-y-4">
              <input
                type="text"
                required
                value={token}
                onChange={(e) => setToken(e.target.value)}
                placeholder="Reset token"
                className="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
              <input
                type="password"
                required
                minLength={8}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                placeholder="New password (min 8 chars)"
                className="w-full px-4 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
              <button
                type="submit"
                className="w-full py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
              >
                Reset Password
              </button>
            </form>
          )}
        </div>
      </main>
    </div>
  );
}

export function UnauthorizedPage() {
  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <Navbar />
      <main className="flex-1 flex items-center justify-center px-4 text-center">
        <div className="max-w-md bg-white rounded-3xl border border-slate-200 p-8 shadow-card">
          <h1 className="text-2xl font-extrabold text-slate-900">Access Restricted</h1>
          <p className="mt-2 text-sm text-slate-600">
            Your current role does not have permission to view this portal page.
          </p>
          <Link
            to="/explore"
            className="mt-6 inline-block px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold"
          >
            Back to Explore Deals
          </Link>
        </div>
      </main>
    </div>
  );
}
