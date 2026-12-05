import { apiClient, asArray } from './api';
import type { ApiResponse, Category, DiscountType, Offer, OfferStatus, PageResponse } from '../types';

export interface CityAreaOption {
  name: string;
  latitude: number;
  longitude: number;
}

export interface CityInfo {
  name: string;
  state: string;
  latitude: number;
  longitude: number;
  areas: CityAreaOption[];
}

export interface OfferPayload {
  title: string;
  description: string;
  categoryId: string;
  discountType: DiscountType;
  discountValue?: number;
  discountLabel?: string;
  termsAndConditions?: string;
  promoCode?: string;
  imageUrl?: string;
  startDate: string;
  expiryDate: string;
  status?: OfferStatus;
}

const EMPTY_PAGE: PageResponse<Offer> = {
  content: [],
  page: 0,
  size: 12,
  totalElements: 0,
  totalPages: 0,
  last: true,
};

function asOfferPage(value: PageResponse<Offer> | null | undefined): PageResponse<Offer> {
  if (!value || typeof value !== 'object') return EMPTY_PAGE;
  return {
    content: Array.isArray(value.content) ? value.content : [],
    page: typeof value.page === 'number' ? value.page : 0,
    size: typeof value.size === 'number' ? value.size : 12,
    totalElements: typeof value.totalElements === 'number' ? value.totalElements : 0,
    totalPages: typeof value.totalPages === 'number' ? value.totalPages : 0,
    last: typeof value.last === 'boolean' ? value.last : true,
  };
}

export const offerService = {
  async getCategories(): Promise<Category[]> {
    const res = await apiClient.get<ApiResponse<Category[]>>('/categories');
    return asArray(res.data?.data);
  },

  async getCities(): Promise<CityInfo[]> {
    const res = await apiClient.get<ApiResponse<CityInfo[]>>('/locations/cities');
    return asArray(res.data?.data);
  },

  async getNearbyOffers(params: {
    latitude: number;
    longitude: number;
    radius?: number;
    category?: string;
    discountType?: DiscountType | '';
    q?: string;
    city?: string;
    area?: string;
    sort?: string;
    page?: number;
    size?: number;
  }): Promise<PageResponse<Offer>> {
    const cleanParams: Record<string, unknown> = {
      latitude: params.latitude,
      longitude: params.longitude,
      radius: params.radius ?? 5,
      page: params.page ?? 0,
      size: params.size ?? 12,
      sort: params.sort ?? 'nearest',
    };
    if (params.category) cleanParams.category = params.category;
    if (params.discountType) cleanParams.discountType = params.discountType;
    if (params.q) cleanParams.q = params.q;
    if (params.city) cleanParams.city = params.city;
    if (params.area && !params.area.startsWith('All ')) cleanParams.area = params.area;

    const res = await apiClient.get<ApiResponse<PageResponse<Offer>>>('/offers/nearby', { params: cleanParams });
    return asOfferPage(res.data?.data);
  },

  async searchOffers(params: {
    city?: string;
    area?: string;
    category?: string;
    discountType?: DiscountType | '';
    q?: string;
    sort?: string;
    page?: number;
    size?: number;
  }): Promise<PageResponse<Offer>> {
    const cleanParams: Record<string, unknown> = {
      page: params.page ?? 0,
      size: params.size ?? 12,
      sort: params.sort ?? 'latest',
    };
    if (params.city) cleanParams.city = params.city;
    if (params.area && !params.area.startsWith('All ')) cleanParams.area = params.area;
    if (params.category) cleanParams.category = params.category;
    if (params.discountType) cleanParams.discountType = params.discountType;
    if (params.q) cleanParams.q = params.q;

    const res = await apiClient.get<ApiResponse<PageResponse<Offer>>>('/offers', { params: cleanParams });
    return asOfferPage(res.data?.data);
  },

  async getFeaturedOffers(): Promise<Offer[]> {
    const res = await apiClient.get<ApiResponse<Offer[]>>('/offers/featured');
    return asArray(res.data?.data);
  },

  async getOffer(id: string): Promise<Offer> {
    const res = await apiClient.get<ApiResponse<Offer>>(`/offers/${id}`);
    return res.data.data;
  },

  async trackEvent(offerId: string, eventType: 'VIEW' | 'DIRECTIONS_CLICK' | 'SHOW_IN_SHOP'): Promise<void> {
    await apiClient.post(`/offers/${offerId}/track`, { eventType });
  },

  async getShopOffers(shopId: string): Promise<Offer[]> {
    const res = await apiClient.get<ApiResponse<Offer[]>>(`/shops/${shopId}/offers`);
    return asArray(res.data?.data);
  },

  async getMyOffers(): Promise<Offer[]> {
    const res = await apiClient.get<ApiResponse<Offer[]>>('/offers/my');
    return asArray(res.data?.data);
  },

  async createOffer(shopId: string, payload: OfferPayload): Promise<Offer> {
    const res = await apiClient.post<ApiResponse<Offer>>(`/shops/${shopId}/offers`, payload);
    return res.data.data;
  },

  async createBranchOffer(branchId: string, payload: OfferPayload): Promise<Offer> {
    const res = await apiClient.post<ApiResponse<Offer>>(`/branches/${branchId}/offers`, payload);
    return res.data.data;
  },

  async updateOffer(offerId: string, payload: OfferPayload): Promise<Offer> {
    const res = await apiClient.put<ApiResponse<Offer>>(`/offers/${offerId}`, payload);
    return res.data.data;
  },

  async updateOfferStatus(offerId: string, status: OfferStatus): Promise<Offer> {
    const res = await apiClient.patch<ApiResponse<Offer>>(`/offers/${offerId}/status`, { status });
    return res.data.data;
  },

  async getFavorites(): Promise<Offer[]> {
    const res = await apiClient.get<ApiResponse<Offer[]>>('/favorites');
    return asArray(res.data?.data);
  },

  async addFavorite(offerId: string): Promise<Offer> {
    const res = await apiClient.post<ApiResponse<Offer>>('/favorites', { offerId });
    return res.data.data;
  },

  async removeFavorite(offerId: string): Promise<void> {
    await apiClient.delete(`/favorites/${offerId}`);
  },

  async createReport(payload: { targetType: 'OFFER' | 'SHOP' | 'MALL'; targetId: string; reason: string; details?: string }): Promise<void> {
    await apiClient.post('/reports', payload);
  },

  async uploadImage(file: File, folder = 'general'): Promise<string> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('folder', folder);
    const res = await apiClient.post<ApiResponse<{ url: string }>>('/uploads/images', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return res.data.data.url;
  },
};
