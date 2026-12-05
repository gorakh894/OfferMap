import { Link } from 'react-router-dom';
import { Clock, Heart, MapPin, Navigation, Store, BadgeCheck } from 'lucide-react';
import type { Offer } from '../../types';
import { offerService } from '../../services/offerService';

interface OfferCardProps {
  offer: Offer;
  onToggleFavorite?: (offer: Offer) => void;
}

export function formatExpiryCountdown(expiryIso: string): string {
  const diffMs = new Date(expiryIso).getTime() - Date.now();
  if (diffMs <= 0) return 'Expired';
  const days = Math.floor(diffMs / (1000 * 60 * 60 * 24));
  if (days >= 1) return `${days}d left`;
  const hours = Math.max(1, Math.floor(diffMs / (1000 * 60 * 60)));
  return `${hours}h left`;
}

export function OfferCard({ offer, onToggleFavorite }: OfferCardProps) {
  const handleDirections = () => {
    void offerService.trackEvent(offer.id, 'DIRECTIONS_CLICK').catch(() => {});
  };

  const directionsUrl = `https://www.google.com/maps/dir/?api=1&destination=${offer.shopLatitude},${offer.shopLongitude}`;

  return (
    <article className="bg-white rounded-2xl border border-slate-200/80 shadow-card hover:shadow-elevated hover:-translate-y-0.5 transition-all duration-200 flex flex-col overflow-hidden">
      <div className="relative h-44 bg-gradient-to-br from-brand-700 via-brand-600 to-violetAccent-600 overflow-hidden">
        {offer.imageUrl ? (
          <img
            src={offer.imageUrl}
            alt={offer.title}
            className="w-full h-full object-cover"
            loading="lazy"
          />
        ) : (
          <div className="w-full h-full flex flex-col items-center justify-center text-white/90 px-4 text-center">
            <span className="text-2xl font-extrabold tracking-tight">{offer.discountLabel}</span>
            <span className="mt-1 text-xs font-medium text-indigo-100 uppercase tracking-wider">
              {offer.categoryName}
            </span>
          </div>
        )}

        <div className="absolute top-3 left-3 flex items-center gap-1.5">
          <span className="px-3 py-1 rounded-full bg-white/95 text-brand-700 text-xs font-extrabold shadow-sm">
            {offer.discountLabel}
          </span>
        </div>

        {onToggleFavorite && (
          <button
            type="button"
            onClick={(e) => {
              e.preventDefault();
              onToggleFavorite(offer);
            }}
            aria-label={offer.favorited ? 'Remove from favorites' : 'Save to favorites'}
            className={`absolute top-3 right-3 w-9 h-9 rounded-full flex items-center justify-center shadow-sm transition ${
              offer.favorited
                ? 'bg-rose-500 text-white'
                : 'bg-white/90 text-slate-600 hover:text-rose-500'
            }`}
          >
            <Heart className={`w-4 h-4 ${offer.favorited ? 'fill-current' : ''}`} />
          </button>
        )}

        <div className="absolute bottom-2.5 left-3 right-3 flex items-center justify-between text-xs text-white">
          <span className="px-2.5 py-0.5 rounded-full bg-slate-900/65 backdrop-blur-sm font-medium inline-flex items-center gap-1">
            <Clock className="w-3 h-3" /> {formatExpiryCountdown(offer.expiryDate)}
          </span>
          {offer.distanceKm !== undefined && offer.distanceKm !== null && (
            <span className="px-2.5 py-0.5 rounded-full bg-slate-900/65 backdrop-blur-sm font-semibold">
              {offer.distanceKm.toFixed(1)} km away
            </span>
          )}
        </div>
      </div>

      <div className="p-5 flex-1 flex flex-col">
        <div className="flex items-center gap-1.5 text-xs font-semibold text-brand-600">
          <Store className="w-3.5 h-3.5 shrink-0" />
          <Link to={`/shops/${offer.shopId}`} className="hover:underline truncate">
            {offer.shopName}
          </Link>
          {offer.shopVerified && <BadgeCheck className="w-3.5 h-3.5 text-emerald-600 shrink-0" />}
        </div>

        <Link to={`/offers/${offer.id}`} className="mt-1.5 block group">
          <h3 className="text-base font-bold text-slate-900 group-hover:text-brand-700 line-clamp-2 transition">
            {offer.title}
          </h3>
        </Link>

        <p className="mt-1.5 text-sm text-slate-600 line-clamp-2 flex-1">{offer.description}</p>

        <div className="mt-4 pt-3.5 border-t border-slate-100 flex items-center justify-between gap-2">
          <div className="flex items-center gap-1 text-xs text-slate-500 min-w-0">
            <MapPin className="w-3.5 h-3.5 shrink-0 text-slate-400" />
            <span className="truncate">{offer.shopArea}, {offer.shopCity}</span>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <a
              href={directionsUrl}
              target="_blank"
              rel="noreferrer"
              onClick={handleDirections}
              className="p-2 rounded-xl border border-slate-200 text-slate-600 hover:text-brand-700 hover:border-brand-300 transition"
              title="Get Directions"
              aria-label={`Get directions to ${offer.shopName}`}
            >
              <Navigation className="w-4 h-4" />
            </a>
            <Link
              to={`/offers/${offer.id}`}
              className="px-3.5 py-2 rounded-xl bg-brand-600 text-white text-xs font-semibold hover:bg-brand-700 transition"
            >
              View Deal
            </Link>
          </div>
        </div>
      </div>
    </article>
  );
}
