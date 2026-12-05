import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  MapPin,
  Search,
  LocateFixed,
  ArrowRight,
  Compass,
  ShieldCheck,
  Store,
  Sparkles,
  Tag,
  Navigation,
  Smartphone,
  TrendingUp,
} from 'lucide-react';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { OfferCard } from '../../components/offers/OfferCard';
import { CardSkeletonGrid } from '../../components/common/UiPrimitives';
import { offerService } from '../../services/offerService';
import { useUserLocation } from '../../context/LocationContext';
import { useToast } from '../../context/ToastContext';
import { SUPPORTED_CITIES } from '../../utils/constants';
import type { Category, Offer } from '../../types';

export function LandingPage() {
  const { location, selectCityArea, requestGpsLocation } = useUserLocation();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [searchQuery, setSearchQuery] = useState('');
  const [categories, setCategories] = useState<Category[]>([]);
  const [featuredOffers, setFeaturedOffers] = useState<Offer[]>([]);
  const [nearbyPreview, setNearbyPreview] = useState<Offer[]>([]);
  const [loading, setLoading] = useState(true);

  const activeCity = SUPPORTED_CITIES.find((c) => c.name === location.city) || SUPPORTED_CITIES[0];

  useEffect(() => {
    let cancelled = false;
    async function load() {
      setLoading(true);
      try {
        const [cats, featured, nearby] = await Promise.all([
          offerService.getCategories(),
          offerService.getFeaturedOffers(),
          offerService.getNearbyOffers({
            latitude: location.latitude,
            longitude: location.longitude,
            radius: 10,
            size: 3,
          }),
        ]);
        if (!cancelled) {
          setCategories(Array.isArray(cats) ? cats : []);
          setFeaturedOffers(Array.isArray(featured) ? featured.slice(0, 6) : []);
          setNearbyPreview(Array.isArray(nearby?.content) ? nearby.content : []);
        }
      } catch {
        // Silent graceful fallback if backend is starting
      } finally {
        if (!cancelled) setLoading(false);
      }
    }
    void load();
    return () => {
      cancelled = true;
    };
  }, [location.latitude, location.longitude]);

  const handleUseCurrentLocation = async () => {
    const res = await requestGpsLocation();
    if (res.ok) {
      showToast('Centered on your current location!', 'success');
    } else if (res.error) {
      showToast(res.error, 'info');
    }
  };

  const handleHeroSearch = (e: React.FormEvent) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (searchQuery.trim()) params.set('q', searchQuery.trim());
    navigate(`/explore?${params.toString()}`);
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />

      {/* HERO SECTION */}
      <section className="relative overflow-hidden bg-gradient-to-br from-brand-950 via-brand-800 to-violetAccent-600 text-white">
        <div className="absolute inset-0 opacity-20 bg-[radial-gradient(circle_at_top_right,#c4b5fd,transparent_50%)]" />
        <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 lg:py-24">
          <div className="max-w-3xl">
            <span className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/15 backdrop-blur-sm text-xs font-semibold text-indigo-100 border border-white/20">
              <MapPin className="w-3.5 h-3.5 text-emerald-300" />
              Live in Nashik, Maharashtra • Verified Local Shops & Malls
            </span>
            <h1 className="mt-5 text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight leading-tight">
              One Map. <br />
              <span className="text-indigo-200">Every Nearby Deal.</span>
            </h1>
            <p className="mt-4 text-base sm:text-lg text-indigo-100/90 max-w-2xl">
              Discover real discounts from verified neighborhood stores, restaurants, supermarkets, and shopping malls right around you — no fake coupons, just walk in and save.
            </p>

            {/* Location & Search Bar */}
            <form
              onSubmit={handleHeroSearch}
              className="mt-8 bg-white rounded-2xl p-2 shadow-elevated flex flex-col md:flex-row gap-2 text-slate-900"
            >
              <div className="flex items-center gap-2 px-3 py-2 bg-slate-50 rounded-xl border border-slate-200/70 md:w-64">
                <MapPin className="w-4 h-4 text-brand-600 shrink-0" />
                <select
                  aria-label="Select area"
                  value={location.area}
                  onChange={(e) => selectCityArea(location.city, e.target.value)}
                  className="w-full bg-transparent text-sm font-semibold text-slate-800 focus:outline-none"
                >
                  {activeCity.areas.map((a) => (
                    <option key={a.name} value={a.name}>
                      {a.name}
                    </option>
                  ))}
                  {location.usingGps && <option value="Current Location">Current Location (GPS)</option>}
                </select>
                <button
                  type="button"
                  onClick={handleUseCurrentLocation}
                  title="Use my current location"
                  aria-label="Use my current location"
                  className="p-1.5 rounded-lg bg-brand-100 text-brand-700 hover:bg-brand-200 transition shrink-0"
                >
                  <LocateFixed className="w-4 h-4" />
                </button>
              </div>

              <div className="flex-1 flex items-center gap-2 px-3">
                <Search className="w-4 h-4 text-slate-400 shrink-0" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search cafes, ethnic wear, electronics, groceries..."
                  className="w-full py-2 text-sm focus:outline-none"
                />
              </div>

              <button
                type="submit"
                className="px-6 py-3 rounded-xl bg-gradient-to-r from-brand-600 to-violetAccent-600 text-white text-sm font-bold hover:opacity-95 transition flex items-center justify-center gap-2"
              >
                Find Deals <ArrowRight className="w-4 h-4" />
              </button>
            </form>

            {/* Quick Nashik Area Chips */}
            <div className="mt-5 flex flex-wrap items-center gap-2">
              <span className="text-xs font-medium text-indigo-200">Popular in Nashik:</span>
              {['College Road', 'Gangapur Road', 'Indira Nagar', 'MG Road', 'Untwadi'].map((area) => (
                <button
                  key={area}
                  type="button"
                  onClick={() => {
                    selectCityArea('Nashik', area);
                    navigate('/explore');
                  }}
                  className="px-3 py-1 rounded-full bg-white/10 hover:bg-white/20 text-xs font-semibold text-white transition"
                >
                  {area}
                </button>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* EXPLORE NEARBY OFFERS PREVIEW */}
      <section className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-14">
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-7">
          <div>
            <span className="text-xs font-bold uppercase tracking-wider text-brand-600">Near {location.area}</span>
            <h2 className="mt-1 text-2xl sm:text-3xl font-extrabold text-slate-900">Explore Nearby Offers</h2>
          </div>
          <div className="flex items-center gap-3">
            <Link
              to="/map"
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl border border-slate-200 bg-white text-sm font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Compass className="w-4 h-4 text-brand-600" /> Open Interactive Map
            </Link>
            <Link
              to="/explore"
              className="inline-flex items-center gap-1 text-sm font-bold text-brand-600 hover:underline"
            >
              View all <ArrowRight className="w-4 h-4" />
            </Link>
          </div>
        </div>

        {loading ? (
          <CardSkeletonGrid count={3} />
        ) : nearbyPreview.length > 0 ? (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {nearbyPreview.map((offer) => (
              <OfferCard key={offer.id} offer={offer} />
            ))}
          </div>
        ) : (
          <div className="bg-white rounded-2xl border border-slate-200 p-8 text-center text-sm text-slate-600">
            Select an area or open the{' '}
            <Link to="/explore" className="text-brand-600 font-semibold hover:underline">
              Explore Offers
            </Link>{' '}
            page to browse active deals.
          </div>
        )}
      </section>

      {/* POPULAR CATEGORIES */}
      <section className="bg-white border-y border-slate-200/80 py-14">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-2xl mx-auto mb-10">
            <span className="text-xs font-bold uppercase tracking-wider text-brand-600">Browse by Interest</span>
            <h2 className="mt-1 text-2xl sm:text-3xl font-extrabold text-slate-900">Popular Categories</h2>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4">
            {categories.map((cat) => (
              <Link
                key={cat.id}
                to={`/explore?category=${cat.slug}`}
                className="group p-5 rounded-2xl border border-slate-200/90 bg-slate-50/70 hover:bg-brand-50 hover:border-brand-300 transition flex flex-col items-start"
              >
                <div className="w-10 h-10 rounded-xl bg-white border border-slate-200 text-brand-600 flex items-center justify-center shadow-sm group-hover:bg-brand-600 group-hover:text-white transition">
                  <Tag className="w-5 h-5" />
                </div>
                <h3 className="mt-3.5 text-sm font-bold text-slate-900 group-hover:text-brand-800">{cat.name}</h3>
                {cat.description && (
                  <p className="mt-1 text-xs text-slate-500 line-clamp-2">{cat.description}</p>
                )}
              </Link>
            ))}
          </div>
        </div>
      </section>

      {/* FEATURED OFFERS */}
      <section className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-14">
        <div className="flex items-end justify-between mb-7">
          <div>
            <span className="text-xs font-bold uppercase tracking-wider text-violetAccent-600">Curated Highlights</span>
            <h2 className="mt-1 text-2xl sm:text-3xl font-extrabold text-slate-900">Featured Deals</h2>
          </div>
          <Link to="/explore" className="text-sm font-bold text-brand-600 hover:underline inline-flex items-center gap-1">
            Explore all <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        {loading ? (
          <CardSkeletonGrid count={3} />
        ) : featuredOffers.length > 0 ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {featuredOffers.map((offer) => (
              <OfferCard key={offer.id} offer={offer} />
            ))}
          </div>
        ) : (
          <div className="bg-white rounded-2xl border border-slate-200 p-8 text-center text-sm text-slate-600">
            No featured deals are active right now. Browse{' '}
            <Link to="/explore" className="text-brand-600 font-semibold hover:underline">
              Explore Offers
            </Link>{' '}
            to discover upcoming store promotions.
          </div>
        )}
      </section>

      {/* HOW OFFERMAP WORKS */}
      <section className="bg-slate-900 text-white py-16">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-2xl mx-auto mb-12">
            <span className="text-xs font-bold uppercase tracking-wider text-indigo-300">Simple & Instant</span>
            <h2 className="mt-1 text-2xl sm:text-3xl font-extrabold">How OfferMap Works</h2>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
            {[
              { icon: <MapPin className="w-6 h-6" />, title: '1. Pick Location', desc: 'Use GPS or pick any Nashik neighborhood manually.' },
              { icon: <Sparkles className="w-6 h-6" />, title: '2. Compare Deals', desc: 'Filter active discounts by category, radius, and offer type.' },
              { icon: <Navigation className="w-6 h-6" />, title: '3. Get Directions', desc: 'Navigate directly to the verified physical store or mall.' },
              { icon: <Smartphone className="w-6 h-6" />, title: '4. Show at Shop', desc: 'Show the live offer pass on your phone at billing.' },
            ].map((step) => (
              <div key={step.title} className="bg-white/5 border border-white/10 rounded-2xl p-6">
                <div className="w-11 h-11 rounded-xl bg-brand-600 text-white flex items-center justify-center">
                  {step.icon}
                </div>
                <h3 className="mt-4 text-base font-bold">{step.title}</h3>
                <p className="mt-1.5 text-sm text-slate-300">{step.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* BENEFITS FOR CUSTOMERS & RETAILERS */}
      <section className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-16 grid grid-cols-1 md:grid-cols-2 gap-8">
        <div className="bg-white rounded-3xl border border-slate-200/90 p-8 shadow-card">
          <div className="w-11 h-11 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
            <ShieldCheck className="w-6 h-6" />
          </div>
          <h3 className="mt-4 text-xl font-extrabold text-slate-900">Why Customers Love OfferMap</h3>
          <ul className="mt-4 space-y-2.5 text-sm text-slate-600">
            <li>• Only verified physical shops and active, non-expired offers.</li>
            <li>• Exact store distance and one-tap directions on OpenStreetMap.</li>
            <li>• Browse freely without login, or sign in to save favorites.</li>
          </ul>
          <Link
            to="/explore"
            className="mt-6 inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold hover:bg-brand-700"
          >
            Start Discovering <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        <div className="bg-gradient-to-br from-brand-700 to-violetAccent-600 text-white rounded-3xl p-8 shadow-elevated">
          <div className="w-11 h-11 rounded-xl bg-white/15 flex items-center justify-center">
            <TrendingUp className="w-6 h-6" />
          </div>
          <h3 className="mt-4 text-xl font-extrabold">Grow Footfall for Your Business</h3>
          <ul className="mt-4 space-y-2.5 text-sm text-indigo-100">
            <li>• Independent shops, retail chains, and malls all supported.</li>
            <li>• Publish branch-specific deals and monitor views & directions clicks.</li>
            <li>• Reach nearby high-intent shoppers across Nashik in minutes.</li>
          </ul>
          <Link
            to="/register"
            className="mt-6 inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-white text-brand-700 text-sm font-bold hover:bg-indigo-50"
          >
            <Store className="w-4 h-4" /> Register Your Business
          </Link>
        </div>
      </section>

      <Footer />
    </div>
  );
}
