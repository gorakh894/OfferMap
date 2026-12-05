import { Link } from 'react-router-dom';
import { MapPin } from 'lucide-react';

export function Footer() {
  return (
    <footer className="bg-slate-950 text-slate-300 mt-16">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 grid grid-cols-1 md:grid-cols-4 gap-8">
        <div className="md:col-span-2">
          <div className="flex items-center gap-2.5 text-white">
            <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-brand-500 to-violetAccent-600 flex items-center justify-center">
              <MapPin className="w-4 h-4" />
            </div>
            <span className="text-lg font-extrabold">OfferMap</span>
          </div>
          <p className="mt-3 text-sm text-slate-400 max-w-md">
            One Map. Every Nearby Deal. Discover genuine discounts from verified shops, restaurants, malls, and retail chains across Nashik.
          </p>
        </div>

        <div>
          <h4 className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-3">Discover</h4>
          <ul className="space-y-2 text-sm">
            <li><Link to="/explore" className="hover:text-white transition">Explore Offers</Link></li>
            <li><Link to="/map" className="hover:text-white transition">Interactive Map</Link></li>
            <li><Link to="/malls" className="hover:text-white transition">Nashik Malls</Link></li>
            <li><Link to="/favorites" className="hover:text-white transition">Saved Favorites</Link></li>
          </ul>
        </div>

        <div>
          <h4 className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-3">For Businesses</h4>
          <ul className="space-y-2 text-sm">
            <li><Link to="/register" className="hover:text-white transition">Register Your Shop</Link></li>
            <li><Link to="/register" className="hover:text-white transition">Retail Chain Onboarding</Link></li>
            <li><Link to="/register" className="hover:text-white transition">Mall Partner Portal</Link></li>
            <li><Link to="/login" className="hover:text-white transition">Partner Sign In</Link></li>
          </ul>
        </div>
      </div>
      <div className="border-t border-slate-800/80 py-4 px-4 text-center text-xs text-slate-500">
        © {new Date().getFullYear()} OfferMap Technologies • Pilot Launch: Nashik, Maharashtra
      </div>
    </footer>
  );
}
