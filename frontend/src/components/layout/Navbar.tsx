import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  MapPin,
  Heart,
  Menu,
  X,
  User,
  LogOut,
  LayoutDashboard,
  Map as MapIcon,
  Compass,
  Building2,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { getDefaultDashboardPath } from '../../routes/ProtectedRoute';

export function Navbar() {
  const { user, isAuthenticated, logout } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    setMobileOpen(false);
    navigate('/');
  };

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-sm font-semibold transition ${
      isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100'
    }`;

  return (
    <header className="sticky top-0 z-40 bg-white/90 backdrop-blur-md border-b border-slate-200/80">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
        <div className="flex items-center gap-6">
          <Link to="/" className="flex items-center gap-2.5 group">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-brand-700 to-violetAccent-600 flex items-center justify-center text-white shadow-sm group-hover:scale-105 transition">
              <MapPin className="w-5 h-5" />
            </div>
            <div className="leading-tight">
              <span className="text-lg font-extrabold tracking-tight text-slate-900">OfferMap</span>
              <span className="hidden sm:block text-[11px] font-medium text-brand-600">Nashik Deals Live</span>
            </div>
          </Link>

          <nav className="hidden md:flex items-center gap-1">
            <NavLink to="/explore" className={navLinkClass}>
              <Compass className="w-4 h-4" />
              Explore Offers
            </NavLink>
            <NavLink to="/map" className={navLinkClass}>
              <MapIcon className="w-4 h-4" />
              Map View
            </NavLink>
            <NavLink to="/malls" className={navLinkClass}>
              <Building2 className="w-4 h-4" />
              Malls
            </NavLink>
            {isAuthenticated && (
              <NavLink to="/favorites" className={navLinkClass}>
                <Heart className="w-4 h-4" />
                Favorites
              </NavLink>
            )}
          </nav>
        </div>

        <div className="hidden md:flex items-center gap-3">
          {isAuthenticated && user ? (
            <>
              {user.role !== 'CUSTOMER' && (
                <Link
                  to={getDefaultDashboardPath(user.role)}
                  className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-brand-50 text-brand-700 text-sm font-semibold hover:bg-brand-100 transition"
                >
                  <LayoutDashboard className="w-4 h-4" />
                  Dashboard
                </Link>
              )}
              <Link
                to="/profile"
                className="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl border border-slate-200 text-sm font-semibold text-slate-700 hover:bg-slate-50"
              >
                <User className="w-4 h-4 text-brand-600" />
                <span className="max-w-[120px] truncate">{user.fullName}</span>
              </Link>
              <button
                type="button"
                onClick={handleLogout}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-sm font-semibold text-slate-600 hover:text-rose-600 hover:bg-rose-50 transition"
              >
                <LogOut className="w-4 h-4" />
                Logout
              </button>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="px-4 py-2 rounded-xl text-sm font-semibold text-slate-700 hover:bg-slate-100 transition"
              >
                Sign In
              </Link>
              <Link
                to="/register"
                className="px-4 py-2 rounded-xl bg-gradient-to-r from-brand-600 to-violetAccent-600 text-white text-sm font-semibold shadow-sm hover:opacity-95 transition"
              >
                Get Started
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          className="md:hidden p-2 rounded-xl text-slate-600 hover:bg-slate-100"
          onClick={() => setMobileOpen((v) => !v)}
          aria-label="Toggle navigation menu"
        >
          {mobileOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
        </button>
      </div>

      {mobileOpen && (
        <div className="md:hidden border-t border-slate-200 bg-white px-4 py-4 space-y-2">
          <NavLink to="/explore" onClick={() => setMobileOpen(false)} className={navLinkClass}>
            <Compass className="w-4 h-4" /> Explore Offers
          </NavLink>
          <NavLink to="/map" onClick={() => setMobileOpen(false)} className={navLinkClass}>
            <MapIcon className="w-4 h-4" /> Interactive Map
          </NavLink>
          <NavLink to="/malls" onClick={() => setMobileOpen(false)} className={navLinkClass}>
            <Building2 className="w-4 h-4" /> Shopping Malls
          </NavLink>
          {isAuthenticated && user ? (
            <>
              <NavLink to="/favorites" onClick={() => setMobileOpen(false)} className={navLinkClass}>
                <Heart className="w-4 h-4" /> Favorites
              </NavLink>
              {user.role !== 'CUSTOMER' && (
                <Link
                  to={getDefaultDashboardPath(user.role)}
                  onClick={() => setMobileOpen(false)}
                  className="block px-3 py-2 rounded-xl bg-brand-50 text-brand-700 text-sm font-semibold"
                >
                  Open Portal Dashboard
                </Link>
              )}
              <Link
                to="/profile"
                onClick={() => setMobileOpen(false)}
                className="block px-3 py-2 rounded-xl text-sm font-semibold text-slate-700"
              >
                Profile ({user.fullName})
              </Link>
              <button
                type="button"
                onClick={handleLogout}
                className="w-full text-left px-3 py-2 rounded-xl text-sm font-semibold text-rose-600"
              >
                Logout
              </button>
            </>
          ) : (
            <div className="pt-2 flex gap-2">
              <Link
                to="/login"
                onClick={() => setMobileOpen(false)}
                className="flex-1 text-center py-2.5 rounded-xl border border-slate-200 text-sm font-semibold text-slate-700"
              >
                Sign In
              </Link>
              <Link
                to="/register"
                onClick={() => setMobileOpen(false)}
                className="flex-1 text-center py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold"
              >
                Register
              </Link>
            </div>
          )}
        </div>
      )}
    </header>
  );
}
