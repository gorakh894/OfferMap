import { apiClient, asArray } from './api';
import type { ApiResponse, Organization, Shop } from '../types';

export interface ShopPayload {
  name: string;
  description?: string;
  mallId?: string;
  floorNumber?: string;
  unitNumber?: string;
  address: string;
  area: string;
  city: string;
  state?: string;
  pincode?: string;
  latitude: number;
  longitude: number;
  phone?: string;
  email?: string;
  openingHours?: string;
  logoUrl?: string;
  coverImageUrl?: string;
  active?: boolean;
}

export interface BranchStaff {
  id: string;
  shopId: string;
  shopName: string;
  userId?: string;
  userFullName?: string;
  invitedEmail: string;
  staffRole: string;
  status: string;
  invitationToken?: string;
  createdAt: string;
}

export const shopService = {
  async createShop(payload: ShopPayload): Promise<Shop> {
    const res = await apiClient.post<ApiResponse<Shop>>('/shops', payload);
    return res.data.data;
  },

  async getMyShops(): Promise<Shop[]> {
    const res = await apiClient.get<ApiResponse<Shop[]>>('/shops/my');
    return asArray(res.data?.data);
  },

  async getShop(id: string): Promise<Shop> {
    const res = await apiClient.get<ApiResponse<Shop>>(`/shops/${id}`);
    return res.data.data;
  },

  async updateShop(id: string, payload: ShopPayload): Promise<Shop> {
    const res = await apiClient.put<ApiResponse<Shop>>(`/shops/${id}`, payload);
    return res.data.data;
  },

  async submitVerification(id: string): Promise<Shop> {
    const res = await apiClient.post<ApiResponse<Shop>>(`/shops/${id}/submit-verification`);
    return res.data.data;
  },

  async createOrganization(payload: {
    name: string;
    description?: string;
    logoUrl?: string;
    websiteUrl?: string;
    contactEmail: string;
    contactPhone?: string;
    gstNumber?: string;
  }): Promise<Organization> {
    const res = await apiClient.post<ApiResponse<Organization>>('/organizations', payload);
    return res.data.data;
  },

  async getMyOrganizations(): Promise<Organization[]> {
    const res = await apiClient.get<ApiResponse<Organization[]>>('/organizations/my');
    return asArray(res.data?.data);
  },

  async getOrganizationBranches(orgId: string): Promise<Shop[]> {
    const res = await apiClient.get<ApiResponse<Shop[]>>(`/organizations/${orgId}/branches`);
    return asArray(res.data?.data);
  },

  async createBranch(orgId: string, payload: ShopPayload & { branchCode?: string }): Promise<Shop> {
    const res = await apiClient.post<ApiResponse<Shop>>(`/organizations/${orgId}/branches`, payload);
    return res.data.data;
  },

  async updateBranch(branchId: string, payload: ShopPayload): Promise<Shop> {
    const res = await apiClient.put<ApiResponse<Shop>>(`/branches/${branchId}`, payload);
    return res.data.data;
  },

  async getMyBranches(): Promise<Shop[]> {
    const res = await apiClient.get<ApiResponse<Shop[]>>('/branches/my');
    return asArray(res.data?.data);
  },

  async listBranchManagers(branchId: string): Promise<BranchStaff[]> {
    const res = await apiClient.get<ApiResponse<BranchStaff[]>>(`/branches/${branchId}/managers`);
    return asArray(res.data?.data);
  },

  async assignBranchManager(branchId: string, email: string): Promise<BranchStaff> {
    const res = await apiClient.post<ApiResponse<BranchStaff>>(`/branches/${branchId}/managers`, {
      email,
      staffRole: 'BRANCH_MANAGER',
    });
    return res.data.data;
  },

  async removeBranchManager(branchId: string, staffId: string): Promise<void> {
    await apiClient.delete(`/branches/${branchId}/managers/${staffId}`);
  },

  async acceptBranchInvitation(payload: { token: string; fullName?: string; password?: string }): Promise<BranchStaff> {
    const res = await apiClient.post<ApiResponse<BranchStaff>>('/branches/invitations/accept', payload);
    return res.data.data;
  },
};
