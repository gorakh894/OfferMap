import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, GitBranch, LayoutDashboard, Navigation, Pause, Play, Plus, Tag, Edit3 } from 'lucide-react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatCard, StatusBadge, EmptyState } from '../../components/common/UiPrimitives';
import { shopService } from '../../services/shopService';
import { offerService } from '../../services/offerService';
import { adminService, type RetailerAnalytics } from '../../services/adminService';
import { getApiErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import type { Offer, OfferStatus, Shop } from '../../types';

const BRANCH_NAV = [
  { label: 'Branch Workspace', to: '/branch/dashboard', icon: <LayoutDashboard className="w-4 h-4" /> },
];

export function BranchDashboardPage() {
  const { showToast } = useToast();
  const [branches, setBranches] = useState<Shop[]>([]);
  const [offers, setOffers] = useState<Offer[]>([]);
  const [analytics, setAnalytics] = useState<RetailerAnalytics | null>(null);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const [b, o, a] = await Promise.all([
        shopService.getMyBranches(),
        offerService.getMyOffers(),
        adminService.getRetailerAnalytics(),
      ]);
      setBranches(b);
      setOffers(o);
      setAnalytics(a);
    } catch {
      // ignore
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const toggleStatus = async (offer: Offer, status: OfferStatus) => {
    try {
      const updated = await offerService.updateOfferStatus(offer.id, status);
      setOffers((prev) => prev.map((item) => (item.id === offer.id ? updated : item)));
      showToast(`Offer ${status.toLowerCase()}`, 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <DashboardLayout
      title="Branch Manager Portal"
      subtitle="Manage offers and engagement metrics for your assigned branch."
      navItems={BRANCH_NAV}
      actions={
        branches.length > 0 ? (
          <Link
            to={`/retailer/offers/new?shopId=${branches[0].id}`}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
          >
            <Plus className="w-4 h-4" /> Publish Branch Offer
          </Link>
        ) : null
      }
    >
      {loading ? (
        <div className="h-48 bg-white rounded-2xl animate-pulse" />
      ) : branches.length === 0 ? (
        <EmptyState
          title="No branch assigned yet"
          description="Ask your retail chain organization admin to invite your email to a branch."
        />
      ) : (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            <StatCard label="Assigned Branches" value={branches.length} icon={<GitBranch className="w-5 h-5" />} />
            <StatCard label="Active Offers" value={analytics?.activeOffers ?? 0} icon={<Tag className="w-5 h-5" />} />
            <StatCard label="Offer Views" value={analytics?.totalOfferViews ?? 0} icon={<Eye className="w-5 h-5" />} />
            <StatCard label="Directions Clicks" value={analytics?.totalDirectionsClicks ?? 0} icon={<Navigation className="w-5 h-5" />} />
          </div>

          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card">
            <h2 className="text-lg font-bold text-slate-900 mb-3">Assigned Branch Details</h2>
            {branches.map((b) => (
              <div key={b.id} className="flex flex-wrap items-center justify-between gap-3 py-2">
                <div>
                  <div className="font-bold text-slate-900">{b.name}</div>
                  <div className="text-xs text-slate-500">{b.address}, {b.area}, {b.city}</div>
                </div>
                <StatusBadge status={b.verificationStatus} />
              </div>
            ))}
          </div>

          <div className="space-y-3">
            <h2 className="text-lg font-bold text-slate-900">Branch Offers</h2>
            {offers.length === 0 ? (
              <EmptyState title="No branch offers yet" description="Publish your first branch-specific deal." />
            ) : (
              offers.map((offer) => (
                <div key={offer.id} className="bg-white rounded-2xl border border-slate-200 p-5 shadow-card flex flex-wrap items-center justify-between gap-4">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="px-2.5 py-0.5 rounded-full bg-brand-50 text-brand-700 text-xs font-extrabold">{offer.discountLabel}</span>
                      <StatusBadge status={offer.status} />
                    </div>
                    <h3 className="mt-1 font-bold text-slate-900">{offer.title}</h3>
                    <p className="text-xs text-slate-500">{offer.viewCount} views • {offer.directionsClickCount} directions</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Link
                      to={`/retailer/offers/${offer.id}/edit`}
                      className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl border border-slate-200 text-xs font-semibold"
                    >
                      <Edit3 className="w-3.5 h-3.5" /> Edit
                    </Link>
                    {offer.status === 'ACTIVE' ? (
                      <button
                        type="button"
                        onClick={() => toggleStatus(offer, 'PAUSED')}
                        className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-slate-100 text-xs font-semibold"
                      >
                        <Pause className="w-3.5 h-3.5" /> Pause
                      </button>
                    ) : offer.status === 'PAUSED' || offer.status === 'DRAFT' ? (
                      <button
                        type="button"
                        onClick={() => toggleStatus(offer, 'ACTIVE')}
                        className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-emerald-600 text-white text-xs font-semibold"
                      >
                        <Play className="w-3.5 h-3.5" /> Activate
                      </button>
                    ) : null}
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
