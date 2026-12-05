import { apiClient } from './api';
import type {
  AccountStatus,
  ApiResponse,
  Category,
  Mall,
  ModerationStatus,
  Offer,
  Organization,
  PageResponse,
  Shop,
  UserProfile,
  VerificationStatus,
} from '../types';

export interface RetailerAnalytics {
  totalShops: number;
  totalOffers: number;
  activeOffers: number;
  expiredOffers: number;
  totalOfferViews: number;
  totalDirectionsClicks: number;
  topViewedOffers: Array<{
    offerId: string;
    title: string;
    shopName: string;
    status: string;
    views: number;
    directionsClicks: number;
  }>;
  offersBreakdown: Array<{
    offerId: string;
    title: string;
    shopName: string;
    status: string;
    views: number;
    directionsClicks: number;
  }>;
  disclaimer: string;
}

export interface OrganizationAnalytics {
  organizationId: string;
  organizationName: string;
  totalBranches: number;
  activeBranches: number;
  totalOffers: number;
  totalViews: number;
  totalDirectionsClicks: number;
  branchPerformance: Array<{
    branchId: string;
    branchName: string;
    area: string;
    verificationStatus: string;
    totalOffers: number;
    activeOffers: number;
    totalViews: number;
    directionsClicks: number;
  }>;
}

export interface MallAnalytics {
  mallId: string;
  mallName: string;
  totalStores: number;
  totalMallPromotions: number;
  activeMallPromotions: number;
  totalMallPromotionViews: number;
  totalStoreOffers: number;
  totalStoreOfferViews: number;
}

export interface AdminDashboardStats {
  totalUsers: number;
  totalRetailers: number;
  verifiedShops: number;
  pendingVerifications: number;
  totalActiveOffers: number;
  totalOfferViews: number;
  openReports: number;
  categoryStats: Array<{
    categoryName: string;
    activeOfferCount: number;
    totalViews: number;
  }>;
}

export interface PendingVerifications {
  shops: Shop[];
  organizations: Organization[];
  malls: Mall[];
}

export interface ReportItem {
  id: string;
  reporterEmail?: string;
  targetType: string;
  targetId: string;
  reason: string;
  details?: string;
  status: string;
  resolutionNote?: string;
  resolvedAt?: string;
  createdAt: string;
}

export const adminService = {
  async getRetailerAnalytics(): Promise<RetailerAnalytics> {
    const res = await apiClient.get<ApiResponse<RetailerAnalytics>>('/analytics/retailer');
    return res.data.data;
  },

  async getOrganizationAnalytics(orgId: string): Promise<OrganizationAnalytics> {
    const res = await apiClient.get<ApiResponse<OrganizationAnalytics>>(`/analytics/organization/${orgId}`);
    return res.data.data;
  },

  async getMallAnalytics(mallId: string): Promise<MallAnalytics> {
    const res = await apiClient.get<ApiResponse<MallAnalytics>>(`/analytics/mall/${mallId}`);
    return res.data.data;
  },

  async getDashboard(): Promise<AdminDashboardStats> {
    const res = await apiClient.get<ApiResponse<AdminDashboardStats>>('/admin/dashboard');
    return res.data.data;
  },

  async getPendingVerifications(): Promise<PendingVerifications> {
    const res = await apiClient.get<ApiResponse<PendingVerifications>>('/admin/verification/pending');
    return res.data.data;
  },

  async verifyShop(id: string, status: VerificationStatus, reason?: string): Promise<Shop> {
    const res = await apiClient.patch<ApiResponse<Shop>>(`/admin/shops/${id}/verify`, { status, reason });
    return res.data.data;
  },

  async verifyOrganization(id: string, status: VerificationStatus, reason?: string): Promise<Organization> {
    const res = await apiClient.patch<ApiResponse<Organization>>(`/admin/organizations/${id}/verify`, { status, reason });
    return res.data.data;
  },

  async verifyMall(id: string, status: VerificationStatus, reason?: string): Promise<Mall> {
    const res = await apiClient.patch<ApiResponse<Mall>>(`/admin/malls/${id}/verify`, { status, reason });
    return res.data.data;
  },

  async listOffersForModeration(page = 0, size = 20): Promise<PageResponse<Offer>> {
    const res = await apiClient.get<ApiResponse<PageResponse<Offer>>>('/admin/offers', { params: { page, size } });
    return res.data.data;
  },

  async moderateOffer(id: string, moderationStatus: ModerationStatus, note?: string): Promise<Offer> {
    const res = await apiClient.patch<ApiResponse<Offer>>(`/admin/offers/${id}/moderate`, { moderationStatus, note });
    return res.data.data;
  },

  async listUsers(page = 0, size = 20): Promise<PageResponse<UserProfile>> {
    const res = await apiClient.get<ApiResponse<PageResponse<UserProfile>>>('/admin/users', { params: { page, size } });
    return res.data.data;
  },

  async updateUserStatus(id: string, status: AccountStatus): Promise<UserProfile> {
    const res = await apiClient.patch<ApiResponse<UserProfile>>(`/admin/users/${id}/status`, { status });
    return res.data.data;
  },

  async listReports(page = 0, size = 20): Promise<PageResponse<ReportItem>> {
    const res = await apiClient.get<ApiResponse<PageResponse<ReportItem>>>('/admin/reports', { params: { page, size } });
    return res.data.data;
  },

  async resolveReport(id: string, status: string, note?: string): Promise<ReportItem> {
    const res = await apiClient.patch<ApiResponse<ReportItem>>(`/admin/reports/${id}`, { status, note });
    return res.data.data;
  },

  async getAllCategories(): Promise<Category[]> {
    const res = await apiClient.get<ApiResponse<Category[]>>('/categories/all');
    return res.data.data;
  },

  async createCategory(payload: { name: string; description?: string; iconName?: string; displayOrder?: number }): Promise<Category> {
    const res = await apiClient.post<ApiResponse<Category>>('/categories', payload);
    return res.data.data;
  },
};
