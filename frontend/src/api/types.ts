export type UserRole = 'CITIZEN' | 'CREATOR' | 'LANDLORD' | 'ADMIN' | 'PUBLIC_ENTITY'

export type SpaceCategory = 'C1' | 'C2' | 'C3' | 'A10'

export type SpaceStatus = 'PENDING_VALIDATION' | 'FREE' | 'REJECTED' | 'SUSPENDED'

export type BookingStatus =
  | 'PENDING_PAYMENT'
  | 'CONTRACT_ACCEPTED'
  | 'PAID'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REFUNDED'

export type EventCategory =
  | 'POPUP_SHOP'
  | 'EXHIBITION'
  | 'WORKSHOP'
  | 'TASTING'
  | 'SOCIAL_EVENT'
  | 'OTHER'

export type MediaType = 'PHOTO' | 'FLOORPLAN_DOC'

export interface ErrorResponse {
  timestamp: string
  status: number
  error: string
  message: string
}

export interface UserProfile {
  id: number
  email: string
  role: UserRole
  roles?: UserRole[]
  fullName: string
  phone?: string
  bio?: string
  avatarUrl?: string
  taxCodeOrVat?: string
}

export interface PublicUserProfile {
  id: number
  fullName: string
  avatarUrl?: string
  bio?: string
  averageRating: number
  reviewsCount: number
}

export interface AuthResponse {
  token: string
  user: UserProfile
}

export interface RegisterRequest {
  email: string
  password: string
  role: UserRole
  fullName: string
  phone?: string
  taxCodeOrVat?: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface UpdateUserRequest {
  fullName?: string
  phone?: string
  bio?: string
  avatarUrl?: string
  taxCodeOrVat?: string
}

export interface EnableRoleRequest {
  role: UserRole
  taxCodeOrVat?: string
}

export interface SpaceMediaItem {
  id: number
  mediaType: MediaType
  fileUrl: string
}

export interface SpaceRequest {
  title: string
  description: string
  address: string
  neighborhood?: string
  latitude: number
  longitude: number
  areaSqm: number
  dailyPrice: number
  category: SpaceCategory
}

export interface SpaceResponse extends SpaceRequest {
  id: number
  landlordId: number
  status: SpaceStatus
  rejectionReason?: string | null
  media: SpaceMediaItem[]
  averageRating?: number
}

export interface BookingQuoteRequest {
  spaceId: number
  startDate: string
  endDate: string
}

export interface BookingQuoteResponse {
  available: boolean
  totalDays: number
  baseAmount: number
  creatorFee: number
  landlordFee: number
  totalChargedAmount: number
  landlordNetPayout: number
}

export interface BookingResponse {
  id: number
  spaceId: number
  creatorId: number
  startDate: string
  endDate: string
  totalDays: number
  totalChargedAmount: number
  landlordNetPayout: number
  status: BookingStatus
  canReview: boolean
}

export interface EventRequest {
  bookingId: number
  title: string
  description: string
  category: EventCategory
  openingHours: string
  coverImageUrl?: string
}

export interface EventResponse extends EventRequest {
  id: number
  spaceId: number
  address: string
  latitude: number
  longitude: number
  startDate: string
  endDate: string
  isActive: boolean
}

export interface ReviewRequest {
  rating: number
  comment?: string
  isPublic: boolean
}

export interface ReviewResponse {
  id: number
  bookingId: number
  authorId: number
  authorName: string
  authorRole: 'CREATOR' | 'LANDLORD'
  targetUserId: number
  spaceId: number
  spaceTitle: string
  rating: number
  comment?: string
  isPublic: boolean
  createdAt: string
}

export interface MunicipalityDashboardResponse {
  reactivatedSpacesCount: number
  totalBookings: number
  totalReactivatedDays: number
  monthlyTrend: Array<{
    month: string
    bookingsCount: number
  }>
}

export interface HeatmapPoint {
  neighborhood: string
  latitude: number
  longitude: number
  weight: number
}