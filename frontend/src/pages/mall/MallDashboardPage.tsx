import { useCallback, useEffect, useState } from 'react';
import { Building2, LayoutDashboard, Plus, Sparkles, Store } from 'lucide-react';
import { DashboardLayout } from '../../components/layout/DashboardLayout';
import { StatCard, StatusBadge } from '../../components/common/UiPrimitives';
import { LocationPickerMap } from '../../components/maps/LocationPickerMap';
import { mallService } from '../../services/mallService';
import { adminService, type MallAnalytics } from '../../services/adminService';
import { getApiErrorMessage } from '../../services/api';
import { useToast } from '../../context/ToastContext';
import type { Mall, MallOffer, Shop } from '../../types';

const MALL_NAV = [
  { label: 'Mall Workspace', to: '/mall/dashboard', icon: <LayoutDashboard className="w-4 h-4" /> },
];

export function MallDashboardPage() {
  const { showToast } = useToast();
  const [malls, setMalls] = useState<Mall[]>([]);
  const [selectedMall, setSelectedMall] = useState<Mall | null>(null);
  const [stores, setStores] = useState<Shop[]>([]);
  const [mallOffers, setMallOffers] = useState<MallOffer[]>([]);
  const [analytics, setAnalytics] = useState<MallAnalytics | null>(null);

  const [showMallForm, setShowMallForm] = useState(false);
  const [mName, setMName] = useState('');
  const [mDesc, setMDesc] = useState('');
  const [mAddr, setMAddr] = useState('');
  const [mArea, setMArea] = useState('Untwadi');
  const [mCity, setMCity] = useState('Nashik');
  const [mLat, setMLat] = useState(19.9918);
  const [mLng, setMLng] = useState(73.7606);

  const [storeName, setStoreName] = useState('');
  const [storeFloor, setStoreFloor] = useState('');
  const [storeUnit, setStoreUnit] = useState('');
  const [storeMgrEmail, setStoreMgrEmail] = useState('');

  const [promoTitle, setPromoTitle] = useState('');
  const [promoDesc, setPromoDesc] = useState('');
  const [promoBanner, setPromoBanner] = useState('MALL FESTIVAL');

  const loadMallDetails = useCallback(async (mall: Mall) => {
    try {
      const [s, mo, an] = await Promise.all([
        mallService.getMallStores(mall.id),
        mallService.getMallOffers(mall.id),
        adminService.getMallAnalytics(mall.id),
      ]);
      setStores(s);
      setMallOffers(mo);
      setAnalytics(an);
    } catch {
      // ignore
    }
  }, []);

  const refresh = useCallback(async () => {
    try {
      const list = await mallService.listMyMalls();
      setMalls(list);
      if (list.length > 0) {
        const target = selectedMall ? list.find((m) => m.id === selectedMall.id) || list[0] : list[0];
        setSelectedMall(target);
        await loadMallDetails(target);
      } else {
        setShowMallForm(true);
      }
    } catch {
      // ignore
    }
  }, [loadMallDetails, selectedMall]);

  useEffect(() => {
    void refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleCreateMall = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const created = await mallService.createMall({
        name: mName,
        description: mDesc,
        address: mAddr,
        area: mArea,
        city: mCity,
        latitude: mLat,
        longitude: mLng,
      });
      showToast('Mall registered and pending verification', 'success');
      setShowMallForm(false);
      setSelectedMall(created);
      await refresh();
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleAddStore = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedMall) return;
    try {
      await mallService.addMallStore(selectedMall.id, {
        name: storeName,
        floorNumber: storeFloor,
        unitNumber: storeUnit,
        managerEmail: storeMgrEmail || undefined,
      });
      showToast('Store added inside mall', 'success');
      setStoreName('');
      setStoreFloor('');
      setStoreUnit('');
      setStoreMgrEmail('');
      await loadMallDetails(selectedMall);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleAddMallPromo = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedMall) return;
    try {
      await mallService.createMallOffer(selectedMall.id, {
        title: promoTitle,
        description: promoDesc,
        bannerLabel: promoBanner,
        startDate: new Date().toISOString(),
        expiryDate: new Date(Date.now() + 30 * 86400000).toISOString(),
        status: 'ACTIVE',
      });
      showToast('Mall-wide promotion published!', 'success');
      setPromoTitle('');
      setPromoDesc('');
      await loadMallDetails(selectedMall);
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  return (
    <DashboardLayout
      title="Mall Management Portal"
      subtitle="Manage mall profile, internal stores, and mall-wide promotions separately from store offers."
      navItems={MALL_NAV}
      actions={
        <button
          type="button"
          onClick={() => setShowMallForm((v) => !v)}
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold"
        >
          <Plus className="w-4 h-4" /> Register Mall
        </button>
      }
    >
      <div className="space-y-6">
        {showMallForm && (
          <form onSubmit={handleCreateMall} className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
            <h2 className="text-lg font-bold text-slate-900">Register Shopping Mall</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <input required value={mName} onChange={(e) => setMName(e.target.value)} placeholder="Mall Name" className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm" />
              <input required value={mAddr} onChange={(e) => setMAddr(e.target.value)} placeholder="Address" className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm" />
              <input required value={mArea} onChange={(e) => setMArea(e.target.value)} placeholder="Area (e.g., Untwadi)" className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm" />
              <input required value={mCity} onChange={(e) => setMCity(e.target.value)} placeholder="City" className="px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm" />
            </div>
            <textarea rows={2} value={mDesc} onChange={(e) => setMDesc(e.target.value)} placeholder="Description" className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm" />
            <LocationPickerMap latitude={mLat} longitude={mLng} onChange={(lat, lng) => { setMLat(lat); setMLng(lng); }} />
            <button type="submit" className="px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
              Submit Mall
            </button>
          </form>
        )}

        {selectedMall && (
          <>
            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card flex flex-wrap items-center justify-between gap-4">
              <div>
                <div className="flex items-center gap-2">
                  <Building2 className="w-5 h-5 text-brand-600" />
                  <h2 className="text-xl font-extrabold text-slate-900">{selectedMall.name}</h2>
                  <StatusBadge status={selectedMall.verificationStatus} />
                </div>
                <p className="text-xs text-slate-500 mt-1">{selectedMall.address}, {selectedMall.area}, {selectedMall.city}</p>
              </div>
              {malls.length > 1 && (
                <select
                  value={selectedMall.id}
                  onChange={(e) => {
                    const next = malls.find((m) => m.id === e.target.value);
                    if (next) {
                      setSelectedMall(next);
                      void loadMallDetails(next);
                    }
                  }}
                  className="px-3 py-2 rounded-xl border border-slate-200 text-sm"
                >
                  {malls.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
                </select>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
              <StatCard label="Internal Stores" value={analytics?.totalStores ?? 0} icon={<Store className="w-5 h-5" />} />
              <StatCard label="Mall-Wide Promotions" value={analytics?.activeMallPromotions ?? 0} icon={<Sparkles className="w-5 h-5" />} />
              <StatCard label="Store Offer Views" value={analytics?.totalStoreOfferViews ?? 0} icon={<Building2 className="w-5 h-5" />} />
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {/* Mall-wide promotions */}
              <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
                <h3 className="text-lg font-bold text-slate-900">Publish Mall-Wide Promotion</h3>
                <form onSubmit={handleAddMallPromo} className="space-y-3">
                  <input required value={promoTitle} onChange={(e) => setPromoTitle(e.target.value)} placeholder="Promotion Title" className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-sm" />
                  <input value={promoBanner} onChange={(e) => setPromoBanner(e.target.value)} placeholder="Banner Label" className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-sm" />
                  <textarea required rows={2} value={promoDesc} onChange={(e) => setPromoDesc(e.target.value)} placeholder="Promotion details" className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-sm" />
                  <button type="submit" className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">
                    Publish Mall Promotion
                  </button>
                </form>

                <div className="pt-3 border-t border-slate-100 space-y-2.5">
                  {mallOffers.map((mo) => (
                    <div key={mo.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200/70">
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-bold text-sm text-slate-900">{mo.title}</span>
                        <StatusBadge status={mo.status} />
                      </div>
                      <p className="text-xs text-slate-600 mt-1">{mo.description}</p>
                    </div>
                  ))}
                </div>
              </div>

              {/* Add Internal Mall Store */}
              <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card space-y-4">
                <h3 className="text-lg font-bold text-slate-900">Add Internal Store</h3>
                <form onSubmit={handleAddStore} className="space-y-3">
                  <input required value={storeName} onChange={(e) => setStoreName(e.target.value)} placeholder="Store Name" className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-sm" />
                  <div className="grid grid-cols-2 gap-3">
                    <input value={storeFloor} onChange={(e) => setStoreFloor(e.target.value)} placeholder="Floor (e.g., 1st Floor)" className="px-3.5 py-2 rounded-xl border border-slate-200 text-sm" />
                    <input value={storeUnit} onChange={(e) => setStoreUnit(e.target.value)} placeholder="Unit No (e.g., 108)" className="px-3.5 py-2 rounded-xl border border-slate-200 text-sm" />
                  </div>
                  <input type="email" value={storeMgrEmail} onChange={(e) => setStoreMgrEmail(e.target.value)} placeholder="Store Manager Email (Optional)" className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-sm" />
                  <button type="submit" className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold">
                    Add Store to Mall
                  </button>
                </form>

                <div className="pt-3 border-t border-slate-100 space-y-2">
                  {stores.map((s) => (
                    <div key={s.id} className="p-3 rounded-xl bg-slate-50 flex items-center justify-between text-xs">
                      <div>
                        <div className="font-bold text-slate-900">{s.name}</div>
                        <div className="text-slate-500">{s.floorNumber} {s.unitNumber ? `• Unit ${s.unitNumber}` : ''}</div>
                      </div>
                      <StatusBadge status={s.verificationStatus} />
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </>
        )}
      </div>
    </DashboardLayout>
  );
}
