import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Navbar } from '../../components/layout/Navbar';
import { shopService } from '../../services/shopService';
import { getApiErrorMessage } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';

export function AcceptInvitationPage() {
  const [params] = useSearchParams();
  const { isAuthenticated } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [token, setToken] = useState(params.get('token') || '');
  const [fullName, setFullName] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await shopService.acceptBranchInvitation({
        token,
        fullName: fullName || undefined,
        password: password || undefined,
      });
      showToast('Branch invitation accepted!', 'success');
      navigate(isAuthenticated ? '/branch/dashboard' : '/login');
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      <Navbar />
      <main className="flex-1 flex items-center justify-center px-4">
        <form onSubmit={handleSubmit} className="w-full max-w-md bg-white rounded-3xl border border-slate-200 p-8 shadow-elevated space-y-4">
          <h1 className="text-2xl font-extrabold text-slate-900">Accept Branch Invitation</h1>
          <p className="text-sm text-slate-600">
            Confirm your invitation token to start managing offers for your assigned branch.
          </p>
          <input
            required
            value={token}
            onChange={(e) => setToken(e.target.value)}
            placeholder="Invitation token"
            className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
          />
          {!isAuthenticated && (
            <>
              <input
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="Full Name (for new account)"
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Password (for new account, min 8 chars)"
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm"
              />
            </>
          )}
          <button
            type="submit"
            disabled={submitting}
            className="w-full py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
          >
            {submitting ? 'Confirming...' : 'Accept Invitation'}
          </button>
        </form>
      </main>
    </div>
  );
}
