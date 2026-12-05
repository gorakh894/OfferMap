import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { ExploreOffersPage } from '../pages/customer/ExploreOffersPage';
import { LocationProvider } from '../context/LocationContext';
import { ToastProvider } from '../context/ToastContext';
import { offerService } from '../services/offerService';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: null,
    isLoading: false,
    isAuthenticated: false,
  }),
}));

vi.mock('../services/offerService', () => ({
  offerService: {
    getCategories: vi.fn(),
    getNearbyOffers: vi.fn(),
    trackEvent: vi.fn().mockResolvedValue(undefined),
  },
}));

describe('ExploreOffersPage API integration', () => {
  beforeEach(() => {
    vi.mocked(offerService.getCategories).mockResolvedValue([
      { id: 'c1', name: 'Food & Dining', slug: 'food-dining', iconName: 'Utensils', displayOrder: 1, isActive: true },
    ]);
    vi.mocked(offerService.getNearbyOffers).mockResolvedValue({
      content: [
        {
          id: 'o1',
          shopId: 's1',
          shopName: 'Godavari Roast & Bake',
          shopSlug: 'godavari-roast',
          shopArea: 'Gangapur Road',
          shopCity: 'Nashik',
          shopAddress: 'Gangapur Road, Nashik',
          shopLatitude: 20.0148,
          shopLongitude: 73.7495,
          shopVerified: true,
          categoryId: 'c1',
          categoryName: 'Food & Dining',
          categorySlug: 'food-dining',
          title: 'BOGO Cold Brew Deal',
          description: 'Buy 1 Get 1 free on artisanal cold brew',
          discountType: 'BOGO',
          discountLabel: 'Buy 1 Get 1',
          startDate: new Date().toISOString(),
          expiryDate: new Date(Date.now() + 7 * 86400000).toISOString(),
          status: 'ACTIVE',
          moderationStatus: 'APPROVED',
          isFeatured: true,
          viewCount: 55,
          directionsClickCount: 12,
          distanceKm: 2.3,
          favorited: false,
          createdAt: new Date().toISOString(),
        },
      ],
      page: 0,
      size: 12,
      totalElements: 1,
      totalPages: 1,
      last: true,
    });
  });

  it('loads categories and nearby offers for default Nashik center', async () => {
    render(
      <MemoryRouter>
        <ToastProvider>
          <LocationProvider>
            <ExploreOffersPage />
          </LocationProvider>
        </ToastProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('BOGO Cold Brew Deal')).toBeInTheDocument();
    });

    expect(offerService.getNearbyOffers).toHaveBeenCalledWith(
      expect.objectContaining({
        latitude: 19.9975,
        longitude: 73.7898,
        radius: 5,
      })
    );
    expect(screen.getByRole('button', { name: 'Food & Dining' })).toBeInTheDocument();
    expect(screen.getByText('2.3 km away')).toBeInTheDocument();
  });
});
