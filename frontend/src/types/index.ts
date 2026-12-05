export type UserRole =
  | 'CUSTOMER'
  | 'INDEPENDENT_RETAILER'
  | 'ORGANIZATION_ADMIN'
  | 'BRANCH_MANAGER'
  | 'MALL_ADMIN'
  | 'PLATFORM_ADMIN';

export type AccountStatus = 'ACTIVE' | 'SUSPENDED' | 'PENDING_VERIFICATION';
export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED' | 'SUSPENDED';
export type ShopType = 'INDEPENDENT' | 'BRANCH' | 'MALL_STORE';
export type DiscountType = 'PERCENTAGE' | 'FIXED_AMOUNT' | 'BOGO' | 'SPECIAL_PROMOTION';
export type OfferStatus = 'DRAFT' | 'ACTIVE' | 'PAUSED' | 'EXPIRED' | 'REJECTED';
export type ModerationStatus = 'PENDING' | 'APPROVED' | 'FLAGGED' | 'REJECTED';

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserProfile {
  id: string;
  email: string;
  fullName: string;
  phone?: string;
  role: UserRole;
  status: AccountStatus;
  emailVerified: boolean;
  preferredCity: string;
  preferredArea?: string;
  avatarUrl?: string;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserProfile;
}

export interface Category {
  id: string;
  name: string;
  slug: string;
  description?: string;
  iconName: string;
  displayOrder: number;
  isActive: boolean;
}

export interface Shop {
  id: string;
  name: string;
  slug: string;
  description?: string;
  shopType: ShopType;
  ownerId?: string;
  organizationId?: string;
  organizationName?: string;
  mallId?: string;
  mallName?: string;
  branchCode?: string;
  floorNumber?: string;
  unitNumber?: string;
  address: string;
  area: string;
  city: string;
  state: string;
  pincode?: string;
  latitude: number;
  longitude: number;
  phone?: string;
  email?: string;
  openingHours?: string;
  logoUrl?: string;
  coverImageUrl?: string;
  galleryImages: string[];
  verificationStatus: VerificationStatus;
  rejectionReason?: string;
  isActive: boolean;
  activeOfferCount?: number;
  createdAt: string;
}

export interface Offer {
  id: string;
  shopId: string;
  shopName: string;
  shopSlug: string;
  shopArea: string;
  shopCity: string;
  shopAddress: string;
  shopLatitude: number;
  shopLongitude: number;
  shopLogoUrl?: string;
  shopVerified: boolean;
  mallId?: string;
  mallName?: string;
  categoryId: string;
  categoryName: string;
  categorySlug: string;
  title: string;
  description: string;
  discountType: DiscountType;
  discountValue?: number;
  discountLabel: string;
  termsAndConditions?: string;
  promoCode?: string;
  imageUrl?: string;
  startDate: string;
  expiryDate: string;
  status: OfferStatus;
  moderationStatus: ModerationStatus;
  moderationNote?: string;
  isFeatured: boolean;
  viewCount: number;
  directionsClickCount: number;
  distanceKm?: number;
  favorited?: boolean;
  createdAt: string;
}

export interface Organization {
  id: string;
  name: string;
  slug: string;
  description?: string;
  logoUrl?: string;
  websiteUrl?: string;
  contactEmail: string;
  contactPhone?: string;
  gstNumber?: string;
  ownerId: string;
  verificationStatus: VerificationStatus;
  rejectionReason?: string;
  branchCount: number;
  createdAt: string;
}

export interface Mall {
  id: string;
  name: string;
  slug: string;
  description?: string;
  address: string;
  area: string;
  city: string;
  state: string;
  pincode?: string;
  latitude: number;
  longitude: number;
  logoUrl?: string;
  coverImageUrl?: string;
  openingHours?: string;
  contactPhone?: string;
  adminUserId: string;
  verificationStatus: VerificationStatus;
  rejectionReason?: string;
  storeCount?: number;
  activeMallOfferCount?: number;
  createdAt: string;
}

export interface MallOffer {
  id: string;
  mallId: string;
  mallName: string;
  mallArea: string;
  mallCity: string;
  categoryId?: string;
  categoryName?: string;
  title: string;
  description: string;
  bannerLabel?: string;
  termsAndConditions?: string;
  imageUrl?: string;
  startDate: string;
  expiryDate: string;
  status: OfferStatus;
  viewCount: number;
  createdAt: string;
}
