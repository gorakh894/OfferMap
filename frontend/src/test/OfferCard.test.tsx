import { describe, it, expect, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { OfferCard } from '../components/offers/OfferCard';
import type { Offer } from '../types';

const sampleOffer: Offer = {
  id: 'offer-1',
  shopId: 'shop-1',
  shopName: 'Kulkarni Heritage Boutique',
  shopSlug: 'kulkarni-heritage',
  shopArea: 'College Road',
  shopCity: 'Nashik',
  shopAddress: '14 College Road',
  shopLatitude: 20.0065,
  shopLongitude: 73.7586,
  shopVerified: true,
  categoryId: 'cat-1',
  categoryName: 'Fashion & Apparel',
  categorySlug: 'fashion-apparel',
  title: 'Festive Ethnic Sale',
  description: 'Flat 40% off on seasonal collection',
  discountType: 'PERCENTAGE',
  discountValue: 40,
  discountLabel: '40% OFF',
  startDate: new Date().toISOString(),
  expiryDate: new Date(Date.now() + 5 * 86400000).toISOString(),
  status: 'ACTIVE',
  moderationStatus: 'APPROVED',
  isFeatured: true,
  viewCount: 120,
  directionsClickCount: 15,
  distanceKm: 1.4,
  favorited: false,
  createdAt: new Date().toISOString(),
};

describe('OfferCard', () => {
  it('renders offer details, distance, and triggers favorite callback', async () => {
    const user = userEvent.setup();
    const onFav = vi.fn();

    render(
      <MemoryRouter>
        <OfferCard offer={sampleOffer} onToggleFavorite={onFav} />
      </MemoryRouter>
    );

    expect(screen.getAllByText('40% OFF').length).toBeGreaterThan(0);
    expect(screen.getByText('Festive Ethnic Sale')).toBeInTheDocument();
    expect(screen.getByText('Kulkarni Heritage Boutique')).toBeInTheDocument();
    expect(screen.getByText('1.4 km away')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /save to favorites/i }));
    expect(onFav).toHaveBeenCalledWith(sampleOffer);
  });
});
