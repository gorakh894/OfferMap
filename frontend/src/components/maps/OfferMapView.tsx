import { useEffect } from 'react';
import { MapContainer, TileLayer, Marker, Popup, Circle, useMap } from 'react-leaflet';
import L from 'leaflet';
import { Link } from 'react-router-dom';
import { Navigation, ExternalLink } from 'lucide-react';
import type { Offer } from '../../types';
import { offerService } from '../../services/offerService';

interface OfferMapViewProps {
  center: { latitude: number; longitude: number };
  radiusKm: number;
  offers: Offer[];
  selectedOfferId?: string;
  onSelectOffer?: (offer: Offer) => void;
  heightClass?: string;
}

function MapViewportUpdater({ latitude, longitude, radiusKm }: { latitude: number; longitude: number; radiusKm: number }) {
  const map = useMap();
  useEffect(() => {
    const zoom = radiusKm <= 2 ? 14 : radiusKm <= 5 ? 13 : radiusKm <= 10 ? 12 : 11;
    map.setView([latitude, longitude], zoom, { animate: true });
  }, [latitude, longitude, radiusKm, map]);
  return null;
}

function createDiscountPinIcon(label: string, active: boolean) {
  const safeLabel = label.replace(/[<>&"']/g, '');
  return L.divIcon({
    className: 'offermap-marker-wrapper',
    html: `<div style="
      display:inline-flex;
      align-items:center;
      justify-content:center;
      padding:4px 10px;
      border-radius:9999px;
      background:${active ? '#7C3AED' : '#4338CA'};
      color:#ffffff;
      font-weight:700;
      font-size:11px;
      white-space:nowrap;
      border:2px solid #ffffff;
      box-shadow:0 4px 12px rgba(49,46,129,0.35);
      transform:translate(-50%,-50%);
    ">${safeLabel}</div>`,
    iconSize: [0, 0],
    iconAnchor: [0, 0],
  });
}

const userLocationIcon = L.divIcon({
  className: 'offermap-user-pin',
  html: `<div style="
    width:16px;
    height:16px;
    border-radius:9999px;
    background:#10B981;
    border:3px solid #ffffff;
    box-shadow:0 0 0 4px rgba(16,185,129,0.28);
    transform:translate(-50%,-50%);
  "></div>`,
  iconSize: [0, 0],
  iconAnchor: [0, 0],
});

export function OfferMapView({
  center,
  radiusKm,
  offers,
  selectedOfferId,
  onSelectOffer,
  heightClass = 'h-[480px]',
}: OfferMapViewProps) {
  return (
    <div className={`w-full ${heightClass} rounded-2xl overflow-hidden border border-slate-200 shadow-card bg-slate-100`}>
      <MapContainer
        center={[center.latitude, center.longitude]}
        zoom={13}
        scrollWheelZoom
        className="w-full h-full"
      >
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <MapViewportUpdater latitude={center.latitude} longitude={center.longitude} radiusKm={radiusKm} />

        <Circle
          center={[center.latitude, center.longitude]}
          radius={radiusKm * 1000}
          pathOptions={{ color: '#4F46E5', fillColor: '#6366F1', fillOpacity: 0.08, weight: 1.5 }}
        />

        <Marker position={[center.latitude, center.longitude]} icon={userLocationIcon}>
          <Popup>
            <div className="text-xs font-semibold text-slate-800">Selected search center</div>
          </Popup>
        </Marker>

        {offers.map((offer) => (
          <Marker
            key={offer.id}
            position={[offer.shopLatitude, offer.shopLongitude]}
            icon={createDiscountPinIcon(offer.discountLabel, offer.id === selectedOfferId)}
            eventHandlers={{
              click: () => onSelectOffer?.(offer),
            }}
          >
            <Popup minWidth={230}>
              <div className="space-y-1.5 py-0.5">
                <div className="inline-block px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700 text-[11px] font-bold">
                  {offer.discountLabel}
                </div>
                <h4 className="font-bold text-slate-900 text-sm leading-snug">{offer.title}</h4>
                <p className="text-xs font-medium text-slate-600">{offer.shopName}</p>
                <p className="text-[11px] text-slate-500">
                  {offer.shopArea}
                  {offer.distanceKm !== undefined && offer.distanceKm !== null ? ` • ${offer.distanceKm.toFixed(1)} km` : ''}
                </p>
                <div className="pt-2 flex items-center gap-2">
                  <Link
                    to={`/offers/${offer.id}`}
                    className="flex-1 inline-flex items-center justify-center gap-1 px-2.5 py-1.5 rounded-lg bg-indigo-600 text-white text-xs font-semibold hover:bg-indigo-700"
                  >
                    View Deal <ExternalLink className="w-3 h-3" />
                  </Link>
                  <a
                    href={`https://www.google.com/maps/dir/?api=1&destination=${offer.shopLatitude},${offer.shopLongitude}`}
                    target="_blank"
                    rel="noreferrer"
                    onClick={() => void offerService.trackEvent(offer.id, 'DIRECTIONS_CLICK').catch(() => {})}
                    className="inline-flex items-center justify-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-200 text-slate-700 text-xs font-semibold hover:bg-slate-50"
                  >
                    <Navigation className="w-3 h-3" /> Go
                  </a>
                </div>
              </div>
            </Popup>
          </Marker>
        ))}
      </MapContainer>
    </div>
  );
}
