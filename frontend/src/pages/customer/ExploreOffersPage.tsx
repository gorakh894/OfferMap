import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  MapPin,
  LocateFixed,
  Search,
  SlidersHorizontal,
  List as ListIcon,
  Map as MapIcon,
} from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { OfferCard } from '../../components/offers/OfferCard';
import { OfferMapView } from '../../components/maps/OfferMapView';
import { CardSkeletonGrid, EmptyState, ErrorState } from '../../components/common/UiPrimitives';
import { offerService } from '../../services/offerService';
import { getApiErrorMessage } from '../../services/api';
import { useUserLocation } from '../../context/LocationContext';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { RADIUS_OPTIONS_KM, SUPPORTED_CITIES } from '../../utils/constants';
import type { Category, DiscountType, Offer, PageResponse } from '../../types';

export function ExploreOffersPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const { location, radiusKm, setRadiusKm, selectCityArea, requestGpsLocation } = useUserLocation();
  const { isAuthenticated } = useAuth();
  const { showToast } = useToast();

  const [viewMode, setViewMode] = useState<'list' | 'map'>('list');
  const [categories, setCategories] = useState<Category[]>([]);
  const [selectedCategory, setSelectedCategory] = useState<string>(searchParams.get('category') || '');
  const [discountType, setDiscountType] = useState<DiscountType | ''>('');
  const [searchInput, setSearchInput] = useState<string>(searchParams.get('q') || '');
  const [appliedQuery, setAppliedQuery] = useState<string>(searchParams.get('q') || '');
  const [sortBy, setSortBy] = useState<'nearest' | 'latest'>('nearest');
  const [page, setPage] = useState(0);

  const [data, setData] = useState<PageResponse<Offer> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const activeCity = SUPPORTED_CITIES.find((c) => c.name === location.city) || SUPPORTED_CITIES[0];

  useEffect(() => {
    void offerService
      .getCategories()
      .then((cats) => setCategories(Array.isArray(cats) ? cats : []))
      .catch(() => {});
  }, []);

  const loadOffers = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await offerService.getNearbyOffers({
        latitude: location.latitude,
        longitude: location.longitude,
        radius: radiusKm,
        category: selectedCategory || undefined,
        discountType,
        q: appliedQuery || undefined,
        city: location.usingGps ? undefined : location.city,
        area: location.usingGps ? undefined : location.area,
        sort: sortBy,
        page,
        size: 12,
      });
      setData(res);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not load nearby offers'));
    } finally {
      setLoading(false);
    }
  }, [location, radiusKm, selectedCategory, discountType, appliedQuery, sortBy, page]);

  useEffect(() => {
    void loadOffers();
  }, [loadOffers]);

  const handleToggleFavorite = async (offer: Offer) => {
    if (!isAuthenticated) {
      showToast('Sign in as a customer to save favorites.', 'info');
      return;
    }
    try {
      if (offer.favorited) {
        await offerService.removeFavorite(offer.id);
        showToast('Removed from favorites', 'info');
      } else {
        await offerService.addFavorite(offer.id);
        showToast('Saved to favorites!', 'success');
      }
      setData((prev) =>
        prev
          ? {
              ...prev,
              content: prev.content.map((item) =>
                item.id === offer.id ? { ...item, favorited: !offer.favorited } : item
              ),
            }
          : prev
      );
    } catch (err) {
      showToast(getApiErrorMessage(err), 'error');
    }
  };

  const handleUseGps = async () => {
    const res = await requestGpsLocation();
    if (res.ok) {
      setPage(0);
      showToast('Updated to your current location', 'success');
    } else if (res.error) {
      showToast(res.error, 'info');
    }
  };

  const handleCategoryChange = (slug: string) => {
    setSelectedCategory(slug);
    setPage(0);
    const next = new URLSearchParams(searchParams);
    if (slug) next.set('category', slug);
    else next.delete('category');
    setSearchParams(next);
  };

  const resetAllFilters = () => {
    setRadiusKm(25);
    setSelectedCategory('');
    setDiscountType('');
    setSearchInput('');
    setAppliedQuery('');
    setPage(0);
    selectCityArea('Nashik', 'All Nashik');
    setSearchParams({});
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />

      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 flex-1">
        {/* Location & Search Controls */}
        <div className="bg-white rounded-2xl border border-slate-200/80 p-5 shadow-card space-y-4">
          <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
            <div className="flex flex-wrap items-center gap-3">
              <div className="flex items-center gap-2 px-3 py-2 rounded-xl bg-slate-50 border border-slate-200">
                <MapPin className="w-4 h-4 text-brand-600" />
                <select
                  aria-label="City"
                  value={location.city}
                  onChange={(e) => {
                    selectCityArea(e.target.value);
                    setPage(0);
                  }}
                  className="bg-transparent text-sm font-semibold text-slate-800 focus:outline-none"
                >
                  {SUPPORTED_CITIES.map((c) => (
                    <option key={c.name} value={c.name}>{c.name}</option>
                  ))}
                </select>
              </div>

              <select
                aria-label="Area"
                value={location.area}
                onChange={(e) => {
                  selectCityArea(location.city, e.target.value);
                  setPage(0);
                }}
                className="px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-sm font-semibold text-slate-800 focus:outline-none"
              >
                {activeCity.areas.map((a) => (
                  <option key={a.name} value={a.name}>{a.name}</option>
                ))}
                {location.usingGps && <option value="Current Location">Current Location (GPS)</option>}
              </select>

              <button
                type="button"
                onClick={handleUseGps}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-brand-50 text-brand-700 text-sm font-semibold hover:bg-brand-100 transition"
              >
                <LocateFixed className="w-4 h-4" /> Use GPS
              </button>

              <select
                aria-label="Radius"
                value={radiusKm}
                onChange={(e) => {
                  setRadiusKm(Number(e.target.value));
                  setPage(0);
                }}
                className="px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-sm font-semibold text-slate-800"
              >
                {RADIUS_OPTIONS_KM.map((r) => (
                  <option key={r} value={r}>Within {r} km</option>
                ))}
              </select>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setViewMode('list')}
                className={`inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-sm font-semibold transition ${
                  viewMode === 'list' ? 'bg-brand-600 text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                <ListIcon className="w-4 h-4" /> List
              </button>
              <button
                type="button"
                onClick={() => setViewMode('map')}
                className={`inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-sm font-semibold transition ${
                  viewMode === 'map' ? 'bg-brand-600 text-white' : 'bg-slate-100 text-slate-700'
                }`}
              >
                <MapIcon className="w-4 h-4" /> Map
              </button>
            </div>
          </div>

          {/* Search + Discount + Sort */}
          <div className="flex flex-col md:flex-row gap-3">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                setAppliedQuery(searchInput);
                setPage(0);
              }}
              className="flex-1 flex gap-2"
            >
              <div className="relative flex-1">
                <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                <input
                  type="text"
                  value={searchInput}
                  onChange={(e) => setSearchInput(e.target.value)}
                  placeholder="Search offers, shops, or areas..."
                  className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
                />
              </div>
              <button
                type="submit"
                className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
              >
                Search
              </button>
            </form>

            <div className="flex flex-wrap items-center gap-2">
              <div className="flex items-center gap-1.5 text-xs font-semibold text-slate-500 mr-1">
                <SlidersHorizontal className="w-4 h-4" /> Filters:
              </div>
              <select
                aria-label="Discount type"
                value={discountType}
                onChange={(e) => {
                  setDiscountType(e.target.value as DiscountType | '');
                  setPage(0);
                }}
                className="px-3 py-2 rounded-xl border border-slate-200 text-sm bg-white"
              >
                <option value="">All Discount Types</option>
                <option value="PERCENTAGE">Percentage OFF</option>
                <option value="FIXED_AMOUNT">Flat ₹ Discount</option>
                <option value="BOGO">Buy 1 Get 1</option>
                <option value="SPECIAL_PROMOTION">Special Promotion</option>
              </select>

              <select
                aria-label="Sort by"
                value={sortBy}
                onChange={(e) => {
                  setSortBy(e.target.value as 'nearest' | 'latest');
                  setPage(0);
                }}
                className="px-3 py-2 rounded-xl border border-slate-200 text-sm bg-white"
              >
                <option value="nearest">Nearest First</option>
                <option value="latest">Latest Deals</option>
              </select>
            </div>
          </div>

          {/* Category Filter Pills */}
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => handleCategoryChange('')}
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap transition ${
                !selectedCategory ? 'bg-brand-600 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
              }`}
            >
              All Categories
            </button>
            {categories.map((cat) => (
              <button
                key={cat.id}
                type="button"
                onClick={() => handleCategoryChange(cat.slug)}
                className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap transition ${
                  selectedCategory === cat.slug
                    ? 'bg-brand-600 text-white'
                    : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                }`}
              >
                {cat.name}
              </button>
            ))}
          </div>
        </div>

        {/* Results */}
        <div className="mt-6">
          {!loading && data && (
            <div className="mb-4 text-sm text-slate-600 font-medium">
              Showing <span className="font-bold text-slate-900">{data.totalElements}</span> active deals within{' '}
              <span className="font-bold text-slate-900">{radiusKm} km</span> of {location.area}
            </div>
          )}

          {loading ? (
            <CardSkeletonGrid count={6} />
          ) : error ? (
            <ErrorState message={error} onRetry={loadOffers} />
          ) : viewMode === 'map' ? (
            <OfferMapView
              center={{ latitude: location.latitude, longitude: location.longitude }}
              radiusKm={radiusKm}
              offers={data?.content ?? []}
              heightClass="h-[580px]"
            />
          ) : !data || data.content.length === 0 ? (
            <EmptyState
              title="No active offers match your filters"
              description="Try expanding your search radius to 10 km or 25 km, or clearing category filters."
              action={
                <button
                  type="button"
                  onClick={resetAllFilters}
                  className="px-4 py-2 rounded-xl bg-brand-600 text-white text-sm font-semibold"
                >
                  Reset Filters (All Nashik)
                </button>
              }
            />
          ) : (
            <>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
                {data.content.map((offer) => (
                  <OfferCard key={offer.id} offer={offer} onToggleFavorite={handleToggleFavorite} />
                ))}
              </div>

              {data.totalPages > 1 && (
                <div className="mt-8 flex items-center justify-center gap-3">
                  <button
                    type="button"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    className="px-4 py-2 rounded-xl border border-slate-200 bg-white text-sm font-semibold disabled:opacity-40"
                  >
                    Previous
                  </button>
                  <span className="text-sm font-medium text-slate-600">
                    Page {page + 1} of {data.totalPages}
                  </span>
                  <button
                    type="button"
                    disabled={data.last}
                    onClick={() => setPage((p) => p + 1)}
                    className="px-4 py-2 rounded-xl border border-slate-200 bg-white text-sm font-semibold disabled:opacity-40"
                  >
                    Next
                  </button>
                </div>
              )}
            </>
          )}
        </div>
      </main>

      <Footer />
    </div>
  );
}
