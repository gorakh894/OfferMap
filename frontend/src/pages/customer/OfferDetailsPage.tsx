import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  BadgeCheck,
  Clock,
  Copy,
  Flag,
  Heart,
  MapPin,
  Navigation,
  QrCode,
  Store,
  X,
} from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { OfferMapView } from '../../components/maps/OfferMapView';
import { ErrorState } from '../../components/common/UiPrimitives';
import { formatExpiryCountdown } from '../../components/offers/OfferCard';
import { offerService } from '../../services/offerService';
import { getApiErrorMessage } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { Offer } from '../../types';

export function OfferDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const { isAuthenticated } = useAuth();
  const { showToast } = useToast();

  const [offer, setOffer] = useState<Offer | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showPassModal, setShowPassModal] = useState(false);
  const [showReportModal, setShowReportModal] = useState(false);
  const [reportReason, setReportReason] = useState('Offer expired or inaccurate');
  const [reportDetails, setReportDetails] = useState('');

  useEffect(() => {
    if (!id) return;
    let cancelled = false;
    setLoading(true);
    offerService
      .getOffer(id)
      .then((res) => {
        if (!cancelled) {
          setOffer(res);
          void offerService.trackEvent(id, 'VIEW').catch(() => {});
        }
      })
      .catch((err) => {
        if (!cancelled) setError(getApiErrorMessage(err, 'Offer not found'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [id]);

  const toggleFavorite = async () => {
    if (!offer) return;
    if (!isAuthenticated) {
      showToast('Please sign in to save favorite offers.', 'info');
      return;
    }
    try {
      if (offer.favorited) {
        await offerService.removeFavorite(offer.id);
        setOffer({ ...offer, favorited: false });
        showToast('Removed from favorites', 'info');
      } else {
        await offerService.addFavorite(offer.id);
        setOffer({ ...offer, favorited: true });
        showToast('Saved to favorites!', 'success');
      }
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleShowInShop = () => {
    if (!offer) return;
    setShowPassModal(true);
    void offerService.trackEvent(offer.id, 'SHOW_IN_SHOP').catch(() => {});
  };

  const handleReportSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!offer) return;
    try {
      await offerService.createReport({
        targetType: 'OFFER',
        targetId: offer.id,
        reason: reportReason,
        details: reportDetails,
      });
      setShowReportModal(false);
      setReportDetails('');
      showToast('Report submitted. Thank you for keeping OfferMap accurate.', 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Sign in to submit a report'), 'error');
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="max-w-5xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 flex-1">
        {loading ? (
          <div className="bg-white rounded-3xl p-8 border border-slate-200 animate-pulse h-96" />
        ) : error || !offer ? (
          <ErrorState message={error || 'Offer unavailable'} />
        ) : (
          <div className="space-y-6">
            <div className="bg-white rounded-3xl border border-slate-200/80 shadow-card overflow-hidden">
              <div className="relative h-56 sm:h-72 bg-gradient-to-br from-brand-800 via-brand-600 to-violetAccent-600">
                {offer.imageUrl ? (
                  <img src={offer.imageUrl} alt={offer.title} className="w-full h-full object-cover" />
                ) : (
                  <div className="w-full h-full flex flex-col items-center justify-center text-white text-center px-6">
                    <span className="text-4xl sm:text-5xl font-extrabold">{offer.discountLabel}</span>
                    <span className="mt-2 text-sm text-indigo-100 font-medium">{offer.categoryName}</span>
                  </div>
                )}
                <div className="absolute top-4 left-4 flex items-center gap-2">
                  <span className="px-4 py-1.5 rounded-full bg-white text-brand-700 text-sm font-extrabold shadow">
                    {offer.discountLabel}
                  </span>
                </div>
              </div>

              <div className="p-6 sm:p-8">
                <div className="flex flex-wrap items-center justify-between gap-4">
                  <Link
                    to={`/shops/${offer.shopId}`}
                    className="inline-flex items-center gap-2 text-sm font-bold text-brand-600 hover:underline"
                  >
                    <Store className="w-4 h-4" />
                    {offer.shopName}
                    {offer.shopVerified && <BadgeCheck className="w-4 h-4 text-emerald-600" />}
                  </Link>

                  <div className="flex items-center gap-2">
                    <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-amber-50 text-amber-800 text-xs font-semibold border border-amber-200">
                      <Clock className="w-3.5 h-3.5" /> {formatExpiryCountdown(offer.expiryDate)}
                    </span>
                    <button
                      type="button"
                      onClick={toggleFavorite}
                      className={`inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl border text-xs font-semibold transition ${
                        offer.favorited
                          ? 'bg-rose-50 border-rose-200 text-rose-600'
                          : 'bg-white border-slate-200 text-slate-700 hover:bg-slate-50'
                      }`}
                    >
                      <Heart className={`w-4 h-4 ${offer.favorited ? 'fill-current' : ''}`} />
                      {offer.favorited ? 'Saved' : 'Save'}
                    </button>
                  </div>
                </div>

                <h1 className="mt-3 text-2xl sm:text-3xl font-extrabold text-slate-900">{offer.title}</h1>
                <p className="mt-3 text-slate-700 leading-relaxed">{offer.description}</p>

                {offer.promoCode && (
                  <div className="mt-5 inline-flex items-center gap-3 px-4 py-2.5 rounded-xl bg-brand-50 border border-dashed border-brand-300">
                    <span className="text-xs font-bold uppercase text-brand-700">Store Code:</span>
                    <code className="font-mono text-sm font-extrabold text-brand-900">{offer.promoCode}</code>
                    <button
                      type="button"
                      onClick={() => {
                        void navigator.clipboard.writeText(offer.promoCode || '');
                        showToast('Promo code copied!', 'success');
                      }}
                      className="text-brand-600 hover:text-brand-800"
                      aria-label="Copy promo code"
                    >
                      <Copy className="w-4 h-4" />
                    </button>
                  </div>
                )}

                <div className="mt-6 flex flex-wrap gap-3">
                  <button
                    type="button"
                    onClick={handleShowInShop}
                    className="inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-gradient-to-r from-brand-600 to-violetAccent-600 text-white text-sm font-bold shadow-sm hover:opacity-95"
                  >
                    <QrCode className="w-4 h-4" /> Show Offer at Shop
                  </button>

                  <a
                    href={`https://www.google.com/maps/dir/?api=1&destination=${offer.shopLatitude},${offer.shopLongitude}`}
                    target="_blank"
                    rel="noreferrer"
                    onClick={() => void offerService.trackEvent(offer.id, 'DIRECTIONS_CLICK').catch(() => {})}
                    className="inline-flex items-center gap-2 px-5 py-3 rounded-xl border border-slate-200 bg-white text-slate-800 text-sm font-semibold hover:bg-slate-50"
                  >
                    <Navigation className="w-4 h-4 text-brand-600" /> Get Directions
                  </a>

                  {isAuthenticated && (
                    <button
                      type="button"
                      onClick={() => setShowReportModal(true)}
                      className="inline-flex items-center gap-1.5 px-4 py-3 rounded-xl text-xs font-semibold text-slate-500 hover:text-rose-600"
                    >
                      <Flag className="w-4 h-4" /> Report Issue
                    </button>
                  )}
                </div>

                <div className="mt-8 pt-6 border-t border-slate-100 grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div>
                    <h3 className="text-sm font-bold text-slate-900">Terms & Validity</h3>
                    <p className="mt-2 text-sm text-slate-600 whitespace-pre-line">
                      {offer.termsAndConditions || 'Show this active OfferMap deal at the store counter prior to billing.'}
                    </p>
                    <p className="mt-3 text-xs text-slate-500">
                      Valid from {new Date(offer.startDate).toLocaleDateString()} until{' '}
                      {new Date(offer.expiryDate).toLocaleString()}
                    </p>
                  </div>

                  <div>
                    <h3 className="text-sm font-bold text-slate-900 mb-2">Store Address</h3>
                    <div className="flex items-start gap-2 text-sm text-slate-600 mb-3">
                      <MapPin className="w-4 h-4 text-brand-600 shrink-0 mt-0.5" />
                      <span>
                        {offer.shopAddress}, {offer.shopArea}, {offer.shopCity}
                      </span>
                    </div>
                    <OfferMapView
                      center={{ latitude: offer.shopLatitude, longitude: offer.shopLongitude }}
                      radiusKm={1}
                      offers={[offer]}
                      heightClass="h-48"
                    />
                  </div>
                </div>
              </div>
            </div>
          </div>
        )}
      </main>

      {/* Show Offer at Shop Modal */}
      {showPassModal && offer && (
        <div className="fixed inset-0 z-50 bg-slate-950/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 shadow-elevated relative text-center">
            <button
              type="button"
              onClick={() => setShowPassModal(false)}
              className="absolute top-4 right-4 p-2 rounded-full hover:bg-slate-100"
              aria-label="Close pass"
            >
              <X className="w-5 h-5" />
            </button>
            <div className="inline-flex px-3 py-1 rounded-full bg-emerald-50 text-emerald-700 text-xs font-bold border border-emerald-200">
              LIVE OFFER PASS
            </div>
            <h2 className="mt-3 text-xl font-extrabold text-slate-900">{offer.shopName}</h2>
            <p className="text-xs text-slate-500">{offer.shopArea}, {offer.shopCity}</p>
            <div className="my-5 py-6 px-4 rounded-2xl bg-gradient-to-br from-brand-700 to-violetAccent-600 text-white">
              <div className="text-3xl font-extrabold">{offer.discountLabel}</div>
              <div className="mt-1 text-sm font-medium text-indigo-100">{offer.title}</div>
              {offer.promoCode && (
                <div className="mt-4 inline-block px-4 py-1.5 rounded-xl bg-white/15 font-mono text-sm font-bold">
                  Code: {offer.promoCode}
                </div>
              )}
            </div>
            <p className="text-xs text-slate-500">
              Show this screen at the billing counter. Valid until {new Date(offer.expiryDate).toLocaleDateString()}.
            </p>
          </div>
        </div>
      )}

      {/* Report Modal */}
      {showReportModal && (
        <div className="fixed inset-0 z-50 bg-slate-950/60 flex items-center justify-center p-4">
          <form
            onSubmit={handleReportSubmit}
            className="bg-white rounded-2xl max-w-md w-full p-6 shadow-elevated space-y-4"
          >
            <h3 className="text-lg font-bold text-slate-900">Report Offer</h3>
            <select
              value={reportReason}
              onChange={(e) => setReportReason(e.target.value)}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            >
              <option>Offer expired or inaccurate</option>
              <option>Shop refused to honor offer</option>
              <option>Incorrect shop location on map</option>
              <option>Spam or misleading promotion</option>
            </select>
            <textarea
              rows={3}
              value={reportDetails}
              onChange={(e) => setReportDetails(e.target.value)}
              placeholder="Optional additional details..."
              className="w-full px-3 py-2 rounded-xl border border-slate-200 text-sm"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowReportModal(false)}
                className="px-4 py-2 rounded-xl border border-slate-200 text-sm font-semibold"
              >
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-rose-600 text-white text-sm font-semibold">
                Submit Report
              </button>
            </div>
          </form>
        </div>
      )}

      <Footer />
    </div>
  );
}
