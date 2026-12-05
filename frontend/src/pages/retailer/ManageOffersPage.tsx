import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Pause, Play, Edit3, Plus } from 'lucide-react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatusBadge, EmptyState } from '../../components/common/UiPrimitives';
import { RETAILER_NAV } from './RetailerDashboardPage';
import { offerService } from '../../services/offerService';
import { getApiErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import type { Offer, OfferStatus } from '../../types';

export function ManageOffersPage() {
  const [offers, setOffers] = useState<Offer[]>([]);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();

  const load = () => {
    setLoading(true);
    offerService.getMyOffers().then(setOffers).catch(() => {}).finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const changeStatus = async (offer: Offer, status: OfferStatus) => {
    try {
      const updated = await offerService.updateOfferStatus(offer.id, status);
      setOffers((prev) => prev.map((o) => (o.id === offer.id ? updated : o)));
      showToast(`Offer marked ${status}`, 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <DashboardLayout
      title="Manage Offers"
      subtitle="Create, edit, pause, or activate your shop offers."
      navItems={RETAILER_NAV}
      actions={
        <Link
          to="/retailer/offers/new"
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
        >
          <Plus className="w-4 h-4" /> Create Offer
        </Link>
      }
    >
      {loading ? (
        <div className="h-48 bg-white rounded-2xl border border-slate-200 animate-pulse" />
      ) : offers.length === 0 ? (
        <EmptyState
          title="No offers created yet"
          description="Publish your first discount deal to attract nearby customers on OfferMap."
          action={
            <Link to="/retailer/offers/new" className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">
              Create Offer
            </Link>
          }
        />
      ) : (
        <div className="space-y-4">
          {offers.map((offer) => (
            <div
              key={offer.id}
              className="bg-white rounded-2xl border border-slate-200 p-5 shadow-card flex flex-col sm:flex-row sm:items-center justify-between gap-4"
            >
              <div className="space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="px-2.5 py-0.5 rounded-full bg-brand-50 text-brand-700 text-xs font-extrabold">
                    {offer.discountLabel}
                  </span>
                  <StatusBadge status={offer.status} />
                  <StatusBadge status={offer.moderationStatus} />
                </div>
                <h3 className="text-base font-bold text-slate-900">{offer.title}</h3>
                <p className="text-xs text-slate-500">
                  {offer.shopName} • {offer.viewCount} views • {offer.directionsClickCount} directions clicks • Expires{' '}
                  {new Date(offer.expiryDate).toLocaleDateString()}
                </p>
              </div>

              <div className="flex items-center gap-2 shrink-0">
                <Link
                  to={`/retailer/offers/${offer.id}/edit`}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl border border-slate-200 text-xs font-semibold hover:bg-slate-50"
                >
                  <Edit3 className="w-3.5 h-3.5" /> Edit
                </Link>
                {offer.status === 'ACTIVE' ? (
                  <button
                    type="button"
                    onClick={() => changeStatus(offer, 'PAUSED')}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-slate-100 text-slate-700 text-xs font-semibold hover:bg-slate-200"
                  >
                    <Pause className="w-3.5 h-3.5" /> Pause
                  </button>
                ) : (offer.status === 'PAUSED' || offer.status === 'DRAFT') ? (
                  <button
                    type="button"
                    onClick={() => changeStatus(offer, 'ACTIVE')}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-emerald-600 text-white text-xs font-semibold hover:bg-emerald-700"
                  >
                    <Play className="w-3.5 h-3.5" /> Activate
                  </button>
                ) : null}
              </div>
            </div>
          ))}
        </div>
      )}
    </DashboardLayout>
  );
}
