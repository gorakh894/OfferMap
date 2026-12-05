import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Building2, Clock, MapPin, Navigation, Sparkles, Store } from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { EmptyState, ErrorState } from '../../components/common/UiPrimitives';
import { mallService } from '../../services/mallService';
import { getApiErrorMessage } from '../../services/api';
import type { Mall, MallOffer, Shop } from '../../types';

export function MallsDirectoryPage() {
  const [malls, setMalls] = useState<Mall[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    mallService.listPublicMalls().then(setMalls).catch(() => {}).finally(() => setLoading(false));
  }, []);

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-10 flex-1">
        <h1 className="text-3xl font-extrabold text-slate-900">Shopping Malls</h1>
        <p className="mt-1 text-slate-600">Explore mall-wide festivals and individual store offers inside verified malls.</p>

        {loading ? (
          <div className="mt-8 grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="h-48 bg-white rounded-2xl animate-pulse border border-slate-200" />
            <div className="h-48 bg-white rounded-2xl animate-pulse border border-slate-200" />
          </div>
        ) : malls.length === 0 ? (
          <div className="mt-8">
            <EmptyState title="No verified malls listed yet" description="Check back soon for Nashik mall listings." />
          </div>
        ) : (
          <div className="mt-8 grid grid-cols-1 md:grid-cols-2 gap-6">
            {malls.map((mall) => (
              <Link
                key={mall.id}
                to={`/malls/${mall.id}`}
                className="bg-white rounded-2xl border border-slate-200 p-6 shadow-card hover:shadow-elevated transition flex flex-col justify-between"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <div className="w-11 h-11 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
                      <Building2 className="w-6 h-6" />
                    </div>
                    <span className="px-3 py-1 rounded-full bg-violet-50 text-violet-700 text-xs font-bold">
                      {mall.activeMallOfferCount || 0} Mall Promotions
                    </span>
                  </div>
                  <h2 className="mt-4 text-xl font-bold text-slate-900">{mall.name}</h2>
                  <p className="mt-1 text-sm text-slate-600 line-clamp-2">{mall.description}</p>
                </div>
                <div className="mt-5 pt-4 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
                  <span className="inline-flex items-center gap-1">
                    <MapPin className="w-3.5 h-3.5 text-brand-600" /> {mall.area}, {mall.city}
                  </span>
                  <span className="font-semibold text-brand-600">{mall.storeCount || 0} Stores →</span>
                </div>
              </Link>
            ))}
          </div>
        )}
      </main>
      <Footer />
    </div>
  );
}

export function MallDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const [mall, setMall] = useState<Mall | null>(null);
  const [stores, setStores] = useState<Shop[]>([]);
  const [mallOffers, setMallOffers] = useState<MallOffer[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    Promise.all([mallService.getMall(id), mallService.getMallStores(id), mallService.getMallOffers(id)])
      .then(([m, s, mo]) => {
        setMall(m);
        setStores(s);
        setMallOffers(mo);
      })
      .catch((err) => setError(getApiErrorMessage(err, 'Mall not found')))
      .finally(() => setLoading(false));
  }, [id]);

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 flex-1">
        {loading ? (
          <div className="h-64 bg-white rounded-3xl animate-pulse" />
        ) : error || !mall ? (
          <ErrorState message={error || 'Mall unavailable'} />
        ) : (
          <div className="space-y-10">
            <div className="bg-gradient-to-br from-brand-900 to-violetAccent-600 text-white rounded-3xl p-8 shadow-elevated">
              <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/15 text-xs font-bold">
                <Building2 className="w-3.5 h-3.5" /> VERIFIED SHOPPING MALL
              </span>
              <h1 className="mt-3 text-3xl font-extrabold">{mall.name}</h1>
              {mall.description && <p className="mt-2 text-indigo-100 max-w-2xl">{mall.description}</p>}
              <div className="mt-5 flex flex-wrap items-center gap-5 text-sm text-indigo-100">
                <span className="inline-flex items-center gap-1.5">
                  <MapPin className="w-4 h-4" /> {mall.address}, {mall.area}, {mall.city}
                </span>
                {mall.openingHours && (
                  <span className="inline-flex items-center gap-1.5">
                    <Clock className="w-4 h-4" /> {mall.openingHours}
                  </span>
                )}
              </div>
              <a
                href={`https://www.google.com/maps/dir/?api=1&destination=${mall.latitude},${mall.longitude}`}
                target="_blank"
                rel="noreferrer"
                className="mt-6 inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white text-brand-700 text-sm font-bold"
              >
                <Navigation className="w-4 h-4" /> Directions to Mall
              </a>
            </div>

            <section>
              <h2 className="text-2xl font-extrabold text-slate-900 mb-4 flex items-center gap-2">
                <Sparkles className="w-5 h-5 text-violetAccent-600" /> Mall-Wide Promotions
              </h2>
              {mallOffers.length === 0 ? (
                <EmptyState title="No mall-wide promotions right now" description="Browse individual stores below for store-specific deals." />
              ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
                  {mallOffers.map((mo) => (
                    <div key={mo.id} className="bg-white rounded-2xl border border-violet-200 p-6 shadow-card">
                      {mo.bannerLabel && (
                        <span className="px-3 py-1 rounded-full bg-violet-100 text-violet-800 text-xs font-extrabold">
                          {mo.bannerLabel}
                        </span>
                      )}
                      <h3 className="mt-3 text-lg font-bold text-slate-900">{mo.title}</h3>
                      <p className="mt-1.5 text-sm text-slate-600">{mo.description}</p>
                      <p className="mt-3 text-xs text-slate-500">
                        Valid until {new Date(mo.expiryDate).toLocaleDateString()}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </section>

            <section>
              <h2 className="text-2xl font-extrabold text-slate-900 mb-4 flex items-center gap-2">
                <Store className="w-5 h-5 text-brand-600" /> Stores Inside {mall.name}
              </h2>
              {stores.length === 0 ? (
                <EmptyState title="No stores listed yet" description="Mall stores will appear here once added." />
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
                  {stores.map((s) => (
                    <Link
                      key={s.id}
                      to={`/shops/${s.id}`}
                      className="bg-white rounded-2xl border border-slate-200 p-5 shadow-card hover:border-brand-300 transition"
                    >
                      <h3 className="font-bold text-slate-900">{s.name}</h3>
                      <p className="mt-1 text-xs text-slate-500">
                        {s.floorNumber ? `${s.floorNumber} ` : ''}{s.unitNumber ? `• Unit ${s.unitNumber}` : ''}
                      </p>
                      <span className="mt-3 inline-block text-xs font-semibold text-brand-600">View Store Offers →</span>
                    </Link>
                  ))}
                </div>
              )}
            </section>
          </div>
        )}
      </main>
      <Footer />
    </div>
  );
}
