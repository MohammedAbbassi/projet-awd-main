export type CampaignStatus = 'DRAFT' | 'ACTIVE' | 'PAUSED' | 'COMPLETED' | 'CANCELLED';

export type ContentType = 'POST' | 'IMAGE' | 'STORY' | 'REEL' | 'VIDEO' | 'CAROUSEL' | 'ARTICLE';

export type SocialPlatform = 'INSTAGRAM' | 'FACEBOOK' | 'TIKTOK' | 'LINKEDIN' | 'YOUTUBE' | 'OTHER';

export type PublicationStatus =
  | 'DRAFT'
  | 'SCHEDULED'
  | 'PUBLISHING'
  | 'PUBLISHED'
  | 'CANCELLED'
  | 'FAILED';

export const CAMPAIGN_STATUSES: readonly CampaignStatus[] = [
  'DRAFT',
  'ACTIVE',
  'PAUSED',
  'COMPLETED',
  'CANCELLED',
];

export const CONTENT_TYPES: readonly ContentType[] = [
  'POST',
  'IMAGE',
  'STORY',
  'REEL',
  'VIDEO',
  'CAROUSEL',
  'ARTICLE',
];

export const SOCIAL_PLATFORMS: readonly SocialPlatform[] = [
  'INSTAGRAM',
  'FACEBOOK',
  'TIKTOK',
  'LINKEDIN',
  'YOUTUBE',
  'OTHER',
];

export const PUBLICATION_STATUSES: readonly PublicationStatus[] = [
  'DRAFT',
  'SCHEDULED',
  'PUBLISHING',
  'PUBLISHED',
  'CANCELLED',
  'FAILED',
];

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}

export interface CampaignRequest {
  storeId?: number | null;
  name: string;
  channel?: string | null;
  objective?: string | null;
  goal?: string | null;
  budget?: number | null;
  startDate?: string | null;
  endDate?: string | null;
  status?: CampaignStatus | null;
}

export interface CampaignResponse {
  id: number;
  campaignId: number;
  storeId: number | null;
  ownerEmail: string;
  name: string;
  channel: string;
  objective: string | null;
  budget: number;
  startDate: string | null;
  endDate: string | null;
  status: CampaignStatus;
  contentsCount: number;
  publicationsCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface ContentRequest {
  title: string;
  description?: string | null;
  mediaUrl?: string | null;
  contentType?: ContentType | null;
}

export interface ContentResponse {
  id: number;
  campaignId: number;
  campaignName: string;
  title: string;
  description: string | null;
  mediaUrl: string | null;
  contentType: ContentType;
  createdAt: string;
  updatedAt: string;
}

export interface SocialAccountRequest {
  storeId?: number | null;
  platform: SocialPlatform;
  accountName: string;
  accountHandle?: string | null;
}

export interface SocialAccountResponse {
  id: number;
  storeId: number | null;
  ownerEmail: string;
  platform: SocialPlatform;
  accountName: string;
  accountHandle: string | null;
  connected: boolean;
  connectedAt: string | null;
  disconnectedAt: string | null;
}

export interface SchedulePublicationRequest {
  campaignId?: number | null;
  contentId?: number | null;
  socialAccountId?: number | null;
  scheduledDate?: string | null;
  content?: string | null;
  title?: string | null;
  mediaUrl?: string | null;
  contentType?: ContentType | null;
  platform?: SocialPlatform | null;
  accountName?: string | null;
  publishAt?: string | null;
  caption?: string | null;
}

export interface UpdatePublicationRequest {
  scheduledDate?: string | null;
  publishAt?: string | null;
  socialAccountId?: number | null;
  contentId?: number | null;
  caption?: string | null;
}

export interface PerformanceMetricRequest {
  reach: number;
  likes: number;
  comments: number;
  shares: number;
}

export interface PerformanceMetricResponse {
  id: number;
  publicationId: number;
  platform: SocialPlatform;
  reach: number;
  likes: number;
  comments: number;
  shares: number;
  engagementRate: number;
  dataSource: string;
  recordedAt: string;
  updatedAt: string;
}

export interface PublicationResponse {
  id: number;
  postId: number;
  campaignId: number;
  storeId: number | null;
  campaignName: string;
  contentId: number;
  contentTitle: string;
  contentDescription: string | null;
  mediaUrl: string | null;
  contentType: ContentType;
  socialAccountId: number;
  platform: SocialPlatform;
  accountName: string;
  scheduledDate: string;
  publishedAt: string | null;
  status: PublicationStatus;
  caption: string | null;
  lastAttemptAt: string | null;
  attemptCount: number;
  failureReason: string | null;
  externalPostId: string | null;
  latestMetrics: PerformanceMetricResponse | null;
  createdAt: string;
  updatedAt: string;
}

export interface PlatformPerformanceSummary {
  platform: SocialPlatform;
  publicationsCount: number;
  publishedCount: number;
  totalReach: number;
  totalLikes: number;
  totalComments: number;
  totalShares: number;
  engagementRate: number;
}

export interface CampaignPerformanceResponse {
  campaignId: number;
  campaignName: string;
  status: CampaignStatus;
  totalPublications: number;
  publishedCount: number;
  scheduledCount: number;
  failedCount: number;
  cancelledCount: number;
  totalReach: number;
  totalLikes: number;
  totalComments: number;
  totalShares: number;
  overallEngagementRate: number;
  platformBreakdown: PlatformPerformanceSummary[];
}

export interface MarketingPerformanceOverviewResponse {
  totalCampaigns: number;
  activeCampaigns: number;
  connectedSocialAccounts: number;
  totalPublications: number;
  publishedPublications: number;
  scheduledPublications: number;
  totalReach: number;
  totalLikes: number;
  totalComments: number;
  totalShares: number;
  overallEngagementRate: number;
  platformBreakdown: PlatformPerformanceSummary[];
  topPublications: PublicationResponse[];
}

export interface ApiErrorResponse {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
  path?: string;
  validationErrors?: Record<string, string> | null;
}

export interface ActuatorHealthResponse {
  status: string;
  components?: Record<string, { status: string; details?: Record<string, unknown> }>;
}

export interface CircuitBreakerSnapshot {
  name: string;
  state: string;
  failureRate?: string;
  slowCallRate?: string;
  bufferedCalls?: number;
  failedCalls?: number;
  notPermittedCalls?: number;
}
