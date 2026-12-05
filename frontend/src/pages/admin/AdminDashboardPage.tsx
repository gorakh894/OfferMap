import { useEffect, useState } from 'react';
import {
  Check,
  Eye,
  Flag,
  LayoutDashboard,
  ShieldAlert,
  Store,
  Tag,
  Users,
  X,
} from 'lucide-react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatCard, StatusBadge } from '../../components/common/UiPrimitives';
import {
  adminService,
  type AdminDashboardStats,
  type PendingVerifications,
  type ReportItem,
} from '../../services/adminService';
import { getApiErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import type { Category, Offer, UserProfile } from '../../types';

const ADMIN_NAV = [
  { label: 'Platform Control', to: '/admin/dashboard', icon: <LayoutDashboard className="w-4 h-4" /> },
];

type AdminTab = 'overview' | 'verifications' | 'offers' | 'users' | 'reports' | 'categories';

export function AdminDashboardPage() {
  const { showToast } = useToast();
  const [tab, setTab] = useState<AdminTab>('overview');
  const [stats, setStats] = useState<AdminDashboardStats | null>(null);
  const [pending, setPending] = useState<PendingVerifications | null>(null);
  const [offers, setOffers] = useState<Offer[]>([]);
  const [users, setUsers] = useState<UserProfile[]>([]);
  const [reports, setReports] = useState<ReportItem[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [newCatName, setNewCatName] = useState('');

  const loadAll = async () => {
    try {
      const [s, p, o, u, r, c] = await Promise.all([
        adminService.getDashboard(),
        adminService.getPendingVerifications(),
        adminService.listOffersForModeration(0, 30),
        adminService.listUsers(0, 30),
        adminService.listReports(0, 30),
        adminService.getAllCategories(),
      ]);
      setStats(s);
      setPending(p);
      setOffers(o.content);
      setUsers(u.content);
      setReports(r.content);
      setCategories(c);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  useEffect(() => {
    void loadAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleVerifyShop = async (id: string, status: 'VERIFIED' | 'REJECTED') => {
    await adminService.verifyShop(id, status, status === 'REJECTED' ? 'Verification details incomplete' : undefined);
    showToast(`Shop ${status.toLowerCase()}`, 'success');
    await loadAll();
  };

  const handleVerifyOrg = async (id: string, status: 'VERIFIED' | 'REJECTED') => {
    await adminService.verifyOrganization(id, status, status === 'REJECTED' ? 'Verification details incomplete' : undefined);
    showToast(`Organization ${status.toLowerCase()}`, 'success');
    await loadAll();
  };

  const handleVerifyMall = async (id: string, status: 'VERIFIED' | 'REJECTED') => {
    await adminService.verifyMall(id, status, status === 'REJECTED' ? 'Verification details incomplete' : undefined);
    showToast(`Mall ${status.toLowerCase()}`, 'success');
    await loadAll();
  };

  const handleModerateOffer = async (id: string, moderationStatus: 'APPROVED' | 'REJECTED') => {
    await adminService.moderateOffer(id, moderationStatus, moderationStatus === 'REJECTED' ? 'Policy violation' : 'Approved');
    showToast(`Offer ${moderationStatus.toLowerCase()}`, 'success');
    await loadAll();
  };

  const handleUserStatus = async (id: string, status: 'ACTIVE' | 'SUSPENDED') => {
    try {
      await adminService.updateUserStatus(id, status);
      showToast(`User marked ${status}`, 'success');
      await loadAll();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleResolveReport = async (id: string, status: 'RESOLVED' | 'DISMISSED') => {
    await adminService.resolveReport(id, status, 'Reviewed by platform admin');
    showToast(`Report ${status.toLowerCase()}`, 'success');
    await loadAll();
  };

  const handleCreateCategory = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newCatName.trim()) return;
    try {
      await adminService.createCategory({ name: newCatName.trim(), displayOrder: categories.length + 1 });
      setNewCatName('');
      showToast('Category added', 'success');
      await loadAll();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <DashboardLayout
      title="Platform Admin Console"
      subtitle="Verify businesses, moderate offers, manage categories, and review user reports."
      navItems={ADMIN_NAV}
    >
      <div className="space-y-6">
        <div className="flex flex-wrap gap-2 bg-white p-2 rounded-2xl border border-slate-200 shadow-card">
          {(
            [
              { id: 'overview', label: 'Overview' },
              { id: 'verifications', label: `Verifications (${stats?.pendingVerifications ?? 0})` },
              { id: 'offers', label: 'Offer Moderation' },
              { id: 'users', label: 'Users' },
              { id: 'reports', label: `Reports (${stats?.openReports ?? 0})` },
              { id: 'categories', label: 'Categories' },
            ] as const
          ).map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id)}
              className={`px-4 py-2 rounded-xl text-xs font-bold transition ${
                tab === t.id ? 'bg-brand-600 text-white' : 'text-slate-600 hover:bg-slate-100'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        {tab === 'overview' && (
          <div className="space-y-6">
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
              <StatCard label="Total Users" value={stats?.totalUsers ?? 0} subtext={`${stats?.totalRetailers ?? 0} business accounts`} icon={<Users className="w-5 h-5" />} />
              <StatCard label="Verified Shops" value={stats?.verifiedShops ?? 0} subtext={`${stats?.pendingVerifications ?? 0} pending review`} icon={<Store className="w-5 h-5" />} />
              <StatCard label="Active Offers" value={stats?.totalActiveOffers ?? 0} icon={<Tag className="w-5 h-5" />} />
              <StatCard label="Total Offer Views" value={stats?.totalOfferViews ?? 0} subtext={`${stats?.openReports ?? 0} open reports`} icon={<Eye className="w-5 h-5" />} />
            </div>

            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card">
              <h2 className="text-lg font-bold text-slate-900 mb-4">Category Statistics</h2>
              <div className="overflow-x-auto">
                <table className="w-full text-sm text-left">
                  <thead className="text-xs uppercase text-slate-500 border-b border-slate-200">
                    <tr>
                      <th className="py-2 pr-4">Category</th>
                      <th className="py-2 pr-4 text-right">Active Offers</th>
                      <th className="py-2 text-right">Total Views</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {stats?.categoryStats.map((c) => (
                      <tr key={c.categoryName}>
                        <td className="py-2.5 pr-4 font-semibold text-slate-900">{c.categoryName}</td>
                        <td className="py-2.5 pr-4 text-right">{c.activeOfferCount}</td>
                        <td className="py-2.5 text-right">{c.totalViews}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {tab === 'verifications' && (
          <div className="space-y-6">
            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-3">
              <h3 className="font-bold text-slate-900">Pending Shops & Branches ({pending?.shops.length ?? 0})</h3>
              {pending?.shops.length === 0 ? (
                <p className="text-sm text-slate-500">No pending shops.</p>
              ) : (
                pending?.shops.map((s) => (
                  <div key={s.id} className="p-4 rounded-xl bg-slate-50 flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="font-bold text-slate-900">{s.name} ({s.shopType})</div>
                      <div className="text-xs text-slate-500">{s.address}, {s.area}, {s.city}</div>
                    </div>
                    <div className="flex gap-2">
                      <button type="button" onClick={() => handleVerifyShop(s.id, 'VERIFIED')} className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-emerald-600 text-white text-xs font-semibold">
                        <Check className="w-3.5 h-3.5" /> Approve
                      </button>
                      <button type="button" onClick={() => handleVerifyShop(s.id, 'REJECTED')} className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-rose-600 text-white text-xs font-semibold">
                        <X className="w-3.5 h-3.5" /> Reject
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>

            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-3">
              <h3 className="font-bold text-slate-900">Pending Organizations ({pending?.organizations.length ?? 0})</h3>
              {pending?.organizations.length === 0 ? (
                <p className="text-sm text-slate-500">No pending organizations.</p>
              ) : (
                pending?.organizations.map((o) => (
                  <div key={o.id} className="p-4 rounded-xl bg-slate-50 flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="font-bold text-slate-900">{o.name}</div>
                      <div className="text-xs text-slate-500">{o.contactEmail} • GST: {o.gstNumber || 'N/A'}</div>
                    </div>
                    <div className="flex gap-2">
                      <button type="button" onClick={() => handleVerifyOrg(o.id, 'VERIFIED')} className="px-3 py-1.5 rounded-xl bg-emerald-600 text-white text-xs font-semibold">Approve</button>
                      <button type="button" onClick={() => handleVerifyOrg(o.id, 'REJECTED')} className="px-3 py-1.5 rounded-xl bg-rose-600 text-white text-xs font-semibold">Reject</button>
                    </div>
                  </div>
                ))
              )}
            </div>

            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-3">
              <h3 className="font-bold text-slate-900">Pending Malls ({pending?.malls.length ?? 0})</h3>
              {pending?.malls.length === 0 ? (
                <p className="text-sm text-slate-500">No pending malls.</p>
              ) : (
                pending?.malls.map((m) => (
                  <div key={m.id} className="p-4 rounded-xl bg-slate-50 flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="font-bold text-slate-900">{m.name}</div>
                      <div className="text-xs text-slate-500">{m.address}, {m.area}, {m.city}</div>
                    </div>
                    <div className="flex gap-2">
                      <button type="button" onClick={() => handleVerifyMall(m.id, 'VERIFIED')} className="px-3 py-1.5 rounded-xl bg-emerald-600 text-white text-xs font-semibold">Approve</button>
                      <button type="button" onClick={() => handleVerifyMall(m.id, 'REJECTED')} className="px-3 py-1.5 rounded-xl bg-rose-600 text-white text-xs font-semibold">Reject</button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        )}

        {tab === 'offers' && (
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-3">
            <h3 className="font-bold text-slate-900">Moderate Marketplace Offers</h3>
            {offers.map((o) => (
              <div key={o.id} className="p-4 rounded-xl bg-slate-50 flex flex-wrap items-center justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-slate-900">{o.title}</span>
                    <StatusBadge status={o.status} />
                    <StatusBadge status={o.moderationStatus} />
                  </div>
                  <div className="text-xs text-slate-500">{o.shopName} • {o.discountLabel}</div>
                </div>
                <div className="flex gap-2">
                  <button type="button" onClick={() => handleModerateOffer(o.id, 'APPROVED')} className="px-3 py-1.5 rounded-xl bg-emerald-600 text-white text-xs font-semibold">Approve</button>
                  <button type="button" onClick={() => handleModerateOffer(o.id, 'REJECTED')} className="px-3 py-1.5 rounded-xl bg-rose-600 text-white text-xs font-semibold">Reject</button>
                </div>
              </div>
            ))}
          </div>
        )}

        {tab === 'users' && (
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="text-xs uppercase text-slate-500 border-b border-slate-200">
                <tr>
                  <th className="py-2 pr-4">User</th>
                  <th className="py-2 pr-4">Role</th>
                  <th className="py-2 pr-4">Status</th>
                  <th className="py-2 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {users.map((u) => (
                  <tr key={u.id}>
                    <td className="py-3 pr-4">
                      <div className="font-bold text-slate-900">{u.fullName}</div>
                      <div className="text-xs text-slate-500">{u.email}</div>
                    </td>
                    <td className="py-3 pr-4 text-xs font-semibold">{u.role}</td>
                    <td className="py-3 pr-4"><StatusBadge status={u.status} /></td>
                    <td className="py-3 text-right">
                      {u.role !== 'PLATFORM_ADMIN' && (
                        u.status === 'ACTIVE' ? (
                          <button type="button" onClick={() => handleUserStatus(u.id, 'SUSPENDED')} className="inline-flex items-center gap-1 px-3 py-1 rounded-lg bg-rose-50 text-rose-700 text-xs font-semibold">
                            <ShieldAlert className="w-3.5 h-3.5" /> Suspend
                          </button>
                        ) : (
                          <button type="button" onClick={() => handleUserStatus(u.id, 'ACTIVE')} className="px-3 py-1 rounded-lg bg-emerald-50 text-emerald-700 text-xs font-semibold">
                            Reactivate
                          </button>
                        )
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {tab === 'reports' && (
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-3">
            <h3 className="font-bold text-slate-900 flex items-center gap-2"><Flag className="w-4 h-4 text-rose-600" /> User Reports</h3>
            {reports.length === 0 ? (
              <p className="text-sm text-slate-500">No reports filed.</p>
            ) : (
              reports.map((r) => (
                <div key={r.id} className="p-4 rounded-xl bg-slate-50 flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-slate-900">{r.targetType}: {r.reason}</span>
                      <StatusBadge status={r.status} />
                    </div>
                    <p className="text-xs text-slate-500 mt-1">{r.details || 'No details'} • Reported by {r.reporterEmail || 'user'}</p>
                  </div>
                  {r.status === 'OPEN' && (
                    <div className="flex gap-2">
                      <button type="button" onClick={() => handleResolveReport(r.id, 'RESOLVED')} className="px-3 py-1.5 rounded-xl bg-emerald-600 text-white text-xs font-semibold">Resolve</button>
                      <button type="button" onClick={() => handleResolveReport(r.id, 'DISMISSED')} className="px-3 py-1.5 rounded-xl border border-slate-200 text-xs font-semibold">Dismiss</button>
                    </div>
                  )}
                </div>
              ))
            )}
          </div>
        )}

        {tab === 'categories' && (
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
            <form onSubmit={handleCreateCategory} className="flex gap-2 max-w-md">
              <input
                required
                value={newCatName}
                onChange={(e) => setNewCatName(e.target.value)}
                placeholder="New category name..."
                className="flex-1 px-3.5 py-2 rounded-xl border border-slate-200 text-sm"
              />
              <button type="submit" className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">
                Add Category
              </button>
            </form>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
              {categories.map((c) => (
                <div key={c.id} className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/70">
                  <div className="font-bold text-sm text-slate-900">{c.name}</div>
                  <div className="text-xs text-slate-500">{c.slug}</div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  );
}
