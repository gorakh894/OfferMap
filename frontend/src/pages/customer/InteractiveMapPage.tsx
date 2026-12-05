import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { LocateFixed, MapPin, Navigation } from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { OfferMapView } from '../../components/maps/OfferMapView';
import { offerService } from '../../services/offerService';
import { useUserLocation } from '../../context/LocationContext';
import { useToast } from '../../context/ToastContext';
import { RADIUS_OPTIONS_KM, SUPPORTED_CITIES } from '../../utils/constants';
import type { Offer } from '../../types';

export function InteractiveMapPage() {
  const { location, radiusKm, setRadiusKm, selectCityArea, requestGpsLocation } = useUserLocation();
  const { showToast } = useToast();
  const [offers, setOffers] = useState<Offer[]>([]);
  const [selectedOffer, setSelectedOffer] = useState<Offer | null>(null);
  const [loading, setLoading] = useState(true);

  const activeCity = SUPPORTED_CITIES.find((c) => c.name === location.city) || SUPPORTED_CITIES[0];

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    offerService
      .getNearbyOffers({
        latitude: location.latitude,
        longitude: location.longitude,
        radius: radiusKm,
        size: 40,
      })
      .then((res) => {
        if (!cancelled) {
          setOffers(res.content);
          if (res.content.length > 0) setSelectedOffer(res.content[0]);
        }
      })
      .catch(() => {})
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [location.latitude, location.longitude, radiusKm]);

  const handleGps = async () => {
    const res = await requestGpsLocation();
    if (res.ok) showToast('Map centered on your location', 'success');
    else if (res.error) showToast(res.error, 'info');
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />

      <div className="bg-white border-b border-slate-200 px-4 sm:px-6 lg:px-8 py-3">
        <div className="max-w-7xl mx-auto flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-2.5">
            <MapPin className="w-4 h-4 text-brand-600" />
            <select
              aria-label="Map area"
              value={location.area}
              onChange={(e) => selectCityArea(location.city, e.target.value)}
              className="px-3 py-1.5 rounded-xl border border-slate-200 text-sm font-semibold bg-slate-50"
            >
              {activeCity.areas.map((a) => (
                <option key={a.name} value={a.name}>{a.name}</option>
              ))}
              {location.usingGps && <option value="Current Location">Current Location (GPS)</option>}
            </select>
            <select
              aria-label="Map radius"
              value={radiusKm}
              onChange={(e) => setRadiusKm(Number(e.target.value))}
              className="px-3 py-1.5 rounded-xl border border-slate-200 text-sm font-semibold bg-slate-50"
            >
              {RADIUS_OPTIONS_KM.map((r) => (
                <option key={r} value={r}>{r} km radius</option>
              ))}
            </select>
            <button
              type="button"
              onClick={handleGps}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-brand-50 text-brand-700 text-sm font-semibold"
            >
              <LocateFixed className="w-4 h-4" /> Near Me
            </button>
          </div>
          <div className="text-sm text-slate-600 font-medium">
            {loading ? 'Searching...' : `${offers.length} nearby deals mapped`}
          </div>
        </div>
      </div>

      <div className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6 grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-8">
          <OfferMapView
            center={{ latitude: location.latitude, longitude: location.longitude }}
            radiusKm={radiusKm}
            offers={offers}
            selectedOfferId={selectedOffer?.id}
            onSelectOffer={setSelectedOffer}
            heightClass="h-[520px] lg:h-[650px]"
          />
        </div>

        <div className="lg:col-span-4 space-y-3 max-h-[650px] overflow-y-auto custom-scrollbar pr-1">
          {offers.length === 0 && !loading && (
            <div className="bg-white rounded-2xl border border-slate-200 p-6 text-center text-sm text-slate-600">
              No deals within {radiusKm} km. Try increasing the radius.
            </div>
          )}
          {offers.map((offer) => (
            <div
              key={offer.id}
              onClick={() => setSelectedOffer(offer)}
              className={`cursor-pointer bg-white rounded-2xl border p-4 transition ${
                selectedOffer?.id === offer.id
                  ? 'border-brand-600 ring-2 ring-brand-100 shadow-card'
                  : 'border-slate-200 hover:border-slate-300'
              }`}
            >
              <div className="flex items-start justify-between gap-2">
                <span className="px-2.5 py-0.5 rounded-full bg-brand-50 text-brand-700 text-xs font-extrabold">
                  {offer.discountLabel}
                </span>
                {offer.distanceKm !== undefined && offer.distanceKm !== null && (
                  <span className="text-xs font-semibold text-slate-500">{offer.distanceKm.toFixed(1)} km</span>
                )}
              </div>
              <h3 className="mt-2 font-bold text-slate-900 text-sm">{offer.title}</h3>
              <p className="text-xs text-slate-600 mt-0.5">{offer.shopName} • {offer.shopArea}</p>
              <div className="mt-3 flex items-center gap-2">
                <Link
                  to={`/offers/${offer.id}`}
                  className="flex-1 text-center py-1.5 rounded-lg bg-brand-600 text-white text-xs font-semibold hover:bg-brand-700"
                >
                  View Deal
                </Link>
                <a
                  href={`https://www.google.com/maps/dir/?api=1&destination=${offer.shopLatitude},${offer.shopLongitude}`}
                  target="_blank"
                  rel="noreferrer"
                  onClick={() => void offerService.trackEvent(offer.id, 'DIRECTIONS_CLICK').catch(() => {})}
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700"
                >
                  <Navigation className="w-3.5 h-3.5" /> Directions
                </a>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
