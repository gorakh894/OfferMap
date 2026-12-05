import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { BadgeCheck, Clock, MapPin, Navigation, Phone } from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { OfferCard } from '../../components/offers/OfferCard';
import { OfferMapView } from '../../components/maps/OfferMapView';
import { EmptyState, ErrorState } from '../../components/common/UiPrimitives';
import { shopService } from '../../services/shopService';
import { offerService } from '../../services/offerService';
import { getApiErrorMessage } from '../../services/api';
import type { Offer, Shop } from '../../types';

export function ShopDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const [shop, setShop] = useState<Shop | null>(null);
  const [offers, setOffers] = useState<Offer[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    Promise.all([shopService.getShop(id), offerService.getShopOffers(id)])
      .then(([s, o]) => {
        setShop(s);
        setOffers(o);
      })
      .catch((err) => setError(getApiErrorMessage(err, 'Shop not found')))
      .finally(() => setLoading(false));
  }, [id]);

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 flex-1">
        {loading ? (
          <div className="h-64 bg-white rounded-3xl border border-slate-200 animate-pulse" />
        ) : error || !shop ? (
          <ErrorState message={error || 'Shop unavailable'} />
        ) : (
          <div className="space-y-8">
            <div className="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 shadow-card grid grid-cols-1 lg:grid-cols-12 gap-6">
              <div className="lg:col-span-7 space-y-4">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="px-3 py-1 rounded-full bg-brand-50 text-brand-700 text-xs font-bold">
                    {shop.shopType.replace('_', ' ')}
                  </span>
                  {shop.verificationStatus === 'VERIFIED' && (
                    <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-emerald-50 text-emerald-700 text-xs font-bold">
                      <BadgeCheck className="w-3.5 h-3.5" /> Verified Shop
                    </span>
                  )}
                </div>

                <h1 className="text-3xl font-extrabold text-slate-900">{shop.name}</h1>
                {shop.description && <p className="text-slate-600">{shop.description}</p>}

                <div className="space-y-2 text-sm text-slate-700 pt-2">
                  <div className="flex items-start gap-2">
                    <MapPin className="w-4 h-4 text-brand-600 mt-0.5 shrink-0" />
                    <span>{shop.address}, {shop.area}, {shop.city} {shop.pincode}</span>
                  </div>
                  {shop.openingHours && (
                    <div className="flex items-center gap-2">
                      <Clock className="w-4 h-4 text-brand-600 shrink-0" />
                      <span>{shop.openingHours}</span>
                    </div>
                  )}
                  {shop.phone && (
                    <div className="flex items-center gap-2">
                      <Phone className="w-4 h-4 text-brand-600 shrink-0" />
                      <span>{shop.phone}</span>
                    </div>
                  )}
                </div>

                <a
                  href={`https://www.google.com/maps/dir/?api=1&destination=${shop.latitude},${shop.longitude}`}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
                >
                  <Navigation className="w-4 h-4" /> Get Directions to Shop
                </a>
              </div>

              <div className="lg:col-span-5">
                <OfferMapView
                  center={{ latitude: shop.latitude, longitude: shop.longitude }}
                  radiusKm={1}
                  offers={offers}
                  heightClass="h-64"
                />
              </div>
            </div>

            <section>
              <h2 className="text-2xl font-extrabold text-slate-900 mb-5">Active Offers at {shop.name}</h2>
              {offers.length === 0 ? (
                <EmptyState
                  title="No active deals right now"
                  description="Check back soon or explore nearby offers in this area."
                />
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                  {offers.map((offer) => (
                    <OfferCard key={offer.id} offer={offer} />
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
