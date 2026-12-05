import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, LayoutDashboard, Navigation, Plus, Store, Tag, TrendingUp } from 'lucide-react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatCard, StatusBadge, EmptyState } from '../../components/common/UiPrimitives';
import { adminService, type RetailerAnalytics } from '../../services/adminService';
import { shopService } from '../../services/shopService';
import type { Shop } from '../../types';

export const RETAILER_NAV = [
  { label: 'Overview', to: '/retailer/dashboard', icon: <LayoutDashboard className="w-4 h-4" /> },
  { label: 'My Shops', to: '/retailer/shops', icon: <Store className="w-4 h-4" /> },
  { label: 'Manage Offers', to: '/retailer/offers', icon: <Tag className="w-4 h-4" /> },
];

export function RetailerDashboardPage() {
  const [analytics, setAnalytics] = useState<RetailerAnalytics | null>(null);
  const [shops, setShops] = useState<Shop[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([adminService.getRetailerAnalytics(), shopService.getMyShops()])
      .then(([a, s]) => {
        setAnalytics(a);
        setShops(s);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  return (
    <DashboardLayout
      title="Retailer Dashboard"
      subtitle="Monitor your shop verification, active deals, and customer interest."
      navItems={RETAILER_NAV}
      actions={
        <Link
          to="/retailer/offers/new"
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
        >
          <Plus className="w-4 h-4" /> New Offer
        </Link>
      }
    >
      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-28 bg-white rounded-2xl border border-slate-200 animate-pulse" />
          ))}
        </div>
      ) : (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            <StatCard
              label="Total Offer Views"
              value={analytics?.totalOfferViews ?? 0}
              subtext="Customer interest views"
              icon={<Eye className="w-5 h-5" />}
            />
            <StatCard
              label="Directions Clicks"
              value={analytics?.totalDirectionsClicks ?? 0}
              subtext="Map navigation taps"
              icon={<Navigation className="w-5 h-5" />}
            />
            <StatCard
              label="Active Offers"
              value={analytics?.activeOffers ?? 0}
              subtext={`${analytics?.expiredOffers ?? 0} expired`}
              icon={<Tag className="w-5 h-5" />}
            />
            <StatCard
              label="Registered Shops"
              value={shops.length}
              subtext={`${shops.filter((s) => s.verificationStatus === 'VERIFIED').length} verified`}
              icon={<Store className="w-5 h-5" />}
            />
          </div>

          {analytics?.disclaimer && (
            <p className="text-xs text-slate-500 bg-white border border-slate-200 rounded-xl px-4 py-2.5">
              Note: {analytics.disclaimer}
            </p>
          )}

          {/* Shops Verification Summary */}
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-slate-900">Your Shops</h2>
              <Link to="/retailer/shops" className="text-sm font-semibold text-brand-600 hover:underline">
                Manage Shops →
              </Link>
            </div>
            {shops.length === 0 ? (
              <EmptyState
                title="No shop registered yet"
                description="Register your shop profile and set its exact map pin to submit for verification."
                action={
                  <Link to="/retailer/shops" className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">
                    Register Shop
                  </Link>
                }
              />
            ) : (
              <div className="divide-y divide-slate-100">
                {shops.map((shop) => (
                  <div key={shop.id} className="py-3.5 flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="font-bold text-slate-900">{shop.name}</div>
                      <div className="text-xs text-slate-500">{shop.address}, {shop.area}, {shop.city}</div>
                    </div>
                    <StatusBadge status={shop.verificationStatus} />
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Top Viewed Offers */}
          <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card">
            <h2 className="text-lg font-bold text-slate-900 mb-4 flex items-center gap-2">
              <TrendingUp className="w-5 h-5 text-brand-600" /> Offer Engagement Breakdown
            </h2>
            {!analytics || analytics.offersBreakdown.length === 0 ? (
              <p className="text-sm text-slate-500">No offers published yet.</p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-sm text-left">
                  <thead className="text-xs uppercase text-slate-500 border-b border-slate-200">
                    <tr>
                      <th className="py-2.5 pr-4">Offer</th>
                      <th className="py-2.5 pr-4">Shop</th>
                      <th className="py-2.5 pr-4">Status</th>
                      <th className="py-2.5 pr-4 text-right">Views</th>
                      <th className="py-2.5 text-right">Directions Clicks</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {analytics.offersBreakdown.map((item) => (
                      <tr key={item.offerId}>
                        <td className="py-3 pr-4 font-semibold text-slate-900">{item.title}</td>
                        <td className="py-3 pr-4 text-slate-600">{item.shopName}</td>
                        <td className="py-3 pr-4"><StatusBadge status={item.status} /></td>
                        <td className="py-3 pr-4 text-right font-semibold">{item.views}</td>
                        <td className="py-3 text-right font-semibold">{item.directionsClicks}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </DashboardLayout>
  );
}
