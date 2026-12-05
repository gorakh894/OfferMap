import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Navbar } from '../../components/layout/Navbar';
import { Footer } from '../../components/layout/Footer';
import { OfferCard } from '../../components/offers/OfferCard';
import { CardSkeletonGrid, EmptyState } from '../../components/common/UiPrimitives';
import { offerService } from '../../services/offerService';
import { useToast } from '../../context/ToastContext';
import type { Offer } from '../../types';

export function FavoritesPage() {
  const [favorites, setFavorites] = useState<Offer[]>([]);
  const [loading, setLoading] = useState(true);
  const { showToast } = useToast();

  useEffect(() => {
    offerService.getFavorites().then(setFavorites).catch(() => {}).finally(() => setLoading(false));
  }, []);

  const handleRemove = async (offer: Offer) => {
    await offerService.removeFavorite(offer.id);
    setFavorites((prev) => prev.filter((o) => o.id !== offer.id));
    showToast('Removed from favorites', 'info');
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <Navbar />
      <main className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-10 flex-1">
        <h1 className="text-3xl font-extrabold text-slate-900 mb-6">Saved Deals</h1>
        {loading ? (
          <CardSkeletonGrid count={3} />
        ) : favorites.length === 0 ? (
          <EmptyState
            title="No saved offers yet"
            description="Tap the heart icon on any deal while exploring to save it here for your shopping trip."
            action={
              <Link to="/explore" className="px-5 py-2.5 rounded-xl bg-brand-600 text-white text-sm font-semibold">
                Explore Nearby Deals
              </Link>
            }
          />
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {favorites.map((offer) => (
              <OfferCard key={offer.id} offer={offer} onToggleFavorite={handleRemove} />
            ))}
          </div>
        )}
      </main>
      <Footer />
    </div>
  );
}
