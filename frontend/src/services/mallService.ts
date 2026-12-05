import { apiClient, asArray } from './api';
import type { ApiResponse, Mall, MallOffer, OfferStatus, Shop } from '../types';

export const mallService = {
  async listPublicMalls(): Promise<Mall[]> {
    const res = await apiClient.get<ApiResponse<Mall[]>>('/malls');
    return asArray(res.data?.data);
  },

  async listMyMalls(): Promise<Mall[]> {
    const res = await apiClient.get<ApiResponse<Mall[]>>('/malls/my');
    return asArray(res.data?.data);
  },

  async getMall(id: string): Promise<Mall> {
    const res = await apiClient.get<ApiResponse<Mall>>(`/malls/${id}`);
    return res.data.data;
  },

  async createMall(payload: {
    name: string;
    description?: string;
    address: string;
    area: string;
    city: string;
    state?: string;
    pincode?: string;
    latitude: number;
    longitude: number;
    openingHours?: string;
    contactPhone?: string;
    logoUrl?: string;
    coverImageUrl?: string;
  }): Promise<Mall> {
    const res = await apiClient.post<ApiResponse<Mall>>('/malls', payload);
    return res.data.data;
  },

  async getMallStores(mallId: string): Promise<Shop[]> {
    const res = await apiClient.get<ApiResponse<Shop[]>>(`/malls/${mallId}/shops`);
    return asArray(res.data?.data);
  },

  async addMallStore(
    mallId: string,
    payload: {
      name: string;
      description?: string;
      floorNumber?: string;
      unitNumber?: string;
      phone?: string;
      email?: string;
      managerEmail?: string;
      openingHours?: string;
    }
  ): Promise<Shop> {
    const res = await apiClient.post<ApiResponse<Shop>>(`/malls/${mallId}/shops`, payload);
    return res.data.data;
  },

  async getMallOffers(mallId: string): Promise<MallOffer[]> {
    const res = await apiClient.get<ApiResponse<MallOffer[]>>(`/malls/${mallId}/offers`);
    return asArray(res.data?.data);
  },

  async createMallOffer(
    mallId: string,
    payload: {
      title: string;
      description: string;
      categoryId?: string;
      bannerLabel?: string;
      termsAndConditions?: string;
      imageUrl?: string;
      startDate: string;
      expiryDate: string;
      status?: OfferStatus;
    }
  ): Promise<MallOffer> {
    const res = await apiClient.post<ApiResponse<MallOffer>>(`/malls/${mallId}/offers`, payload);
    return res.data.data;
  },
};
