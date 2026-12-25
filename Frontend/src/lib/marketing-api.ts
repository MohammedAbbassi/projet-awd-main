import type {
  CampaignPerformanceResponse,
  CampaignRequest,
  CampaignResponse,
  CampaignStatus,
  ContentRequest,
  ContentResponse,
  ContentType,
  MarketingPerformanceOverviewResponse,
  PageResponse,
  PerformanceMetricRequest,
  PerformanceMetricResponse,
  PublicationResponse,
  PublicationStatus,
  SchedulePublicationRequest,
  SocialAccountRequest,
  SocialAccountResponse,
  SocialPlatform,
  UpdatePublicationRequest,
} from '@/types/marketing';
import { normalizeLocalDateTimeInput } from './api-error';
import { APP_ENV } from './env';
import { httpRequest } from './http-client';

export interface CampaignQueryParams {
  status?: CampaignStatus | '';
  channel?: string;
  storeId?: number | null;
  search?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: 'asc' | 'desc';
}

export interface ContentQueryParams {
  campaignId?: number | null;
  contentType?: ContentType | '';
  search?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: 'asc' | 'desc';
}

export interface PublicationQueryParams {
  campaignId?: number | null;
  status?: PublicationStatus | '';
  platform?: SocialPlatform | '';
  from?: string | null;
  to?: string | null;
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: 'asc' | 'desc';
}

function buildQuery(entries: Array<[string, string | number | boolean | null | undefined]>): string {
  const sp = new URLSearchParams();
  for (const [k, v] of entries) {
    if (v !== undefined && v !== null && String(v).trim() !== '') {
      sp.set(k, String(v).trim());
    }
  }
  const qs = sp.toString();
  return qs ? `?${qs}` : '';
}

const base = APP_ENV.apiBaseUrl;

export const marketingApi = {
  // Campaigns
  getCampaigns(filters: CampaignQueryParams = {}): Promise<PageResponse<CampaignResponse>> {
    const qs = buildQuery([
      ['page', filters.page ?? 0],
      ['size', filters.size ?? 10],
      ['sortBy', filters.sortBy ?? 'createdAt'],
      ['direction', filters.direction ?? 'desc'],
      ['status', filters.status],
      ['channel', filters.channel],
      ['storeId', filters.storeId && filters.storeId > 0 ? filters.storeId : null],
      ['search', filters.search],
    ]);
    return httpRequest<PageResponse<CampaignResponse>>(`${base}/campaigns${qs}`);
  },

  getCampaignById(id: number): Promise<CampaignResponse> {
    return httpRequest<CampaignResponse>(`${base}/campaigns/${id}`);
  },

  createCampaign(payload: CampaignRequest): Promise<CampaignResponse> {
    return httpRequest<CampaignResponse>(`${base}/campaigns`, { method: 'POST', body: payload });
  },

  updateCampaign(id: number, payload: CampaignRequest): Promise<CampaignResponse> {
    return httpRequest<CampaignResponse>(`${base}/campaigns/${id}`, { method: 'PUT', body: payload });
  },

  updateCampaignStatus(id: number, status: CampaignStatus): Promise<CampaignResponse> {
    return httpRequest<CampaignResponse>(`${base}/campaigns/${id}/status`, {
      method: 'PATCH',
      body: { status },
    });
  },

  deleteCampaign(id: number): Promise<void> {
    return httpRequest<void>(`${base}/campaigns/${id}`, { method: 'DELETE' });
  },

  // Contents
  getContents(filters: ContentQueryParams = {}): Promise<PageResponse<ContentResponse>> {
    const qs = buildQuery([
      ['page', filters.page ?? 0],
      ['size', filters.size ?? 12],
      ['sortBy', filters.sortBy ?? 'createdAt'],
      ['direction', filters.direction ?? 'desc'],
      ['campaignId', filters.campaignId && filters.campaignId > 0 ? filters.campaignId : null],
      ['contentType', filters.contentType],
      ['search', filters.search],
    ]);
    return httpRequest<PageResponse<ContentResponse>>(`${base}/contents${qs}`);
  },

  getCampaignContents(campaignId: number): Promise<ContentResponse[]> {
    return httpRequest<ContentResponse[]>(`${base}/campaigns/${campaignId}/contents`);
  },

  createContent(campaignId: number, payload: ContentRequest): Promise<ContentResponse> {
    return httpRequest<ContentResponse>(`${base}/campaigns/${campaignId}/contents`, {
      method: 'POST',
      body: payload,
    });
  },

  editContent(id: number, payload: ContentRequest): Promise<ContentResponse> {
    return httpRequest<ContentResponse>(`${base}/contents/${id}`, { method: 'PUT', body: payload });
  },

  deleteContent(id: number): Promise<void> {
    return httpRequest<void>(`${base}/contents/${id}`, { method: 'DELETE' });
  },

  // Social Accounts
  getSocialAccounts(
    filters: { platform?: SocialPlatform | ''; connected?: boolean | null } = {}
  ): Promise<SocialAccountResponse[]> {
    const qs = buildQuery([
      ['platform', filters.platform],
      ['connected', filters.connected],
    ]);
    return httpRequest<SocialAccountResponse[]>(`${base}/social-accounts${qs}`);
  },

  connectSocialAccount(payload: SocialAccountRequest): Promise<SocialAccountResponse> {
    return httpRequest<SocialAccountResponse>(`${base}/social-accounts`, {
      method: 'POST',
      body: payload,
    });
  },

  updateSocialAccount(id: number, payload: SocialAccountRequest): Promise<SocialAccountResponse> {
    return httpRequest<SocialAccountResponse>(`${base}/social-accounts/${id}`, {
      method: 'PUT',
      body: payload,
    });
  },

  reconnectSocialAccount(id: number): Promise<SocialAccountResponse> {
    return httpRequest<SocialAccountResponse>(`${base}/social-accounts/${id}/connect`, {
      method: 'PATCH',
      body: {},
    });
  },

  disconnectSocialAccount(id: number): Promise<SocialAccountResponse> {
    return httpRequest<SocialAccountResponse>(`${base}/social-accounts/${id}/disconnect`, {
      method: 'PATCH',
      body: {},
    });
  },

  deleteSocialAccount(id: number): Promise<void> {
    return httpRequest<void>(`${base}/social-accounts/${id}`, { method: 'DELETE' });
  },

  // Scheduled Publications
  getPublications(filters: PublicationQueryParams = {}): Promise<PageResponse<PublicationResponse>> {
    const qs = buildQuery([
      ['page', filters.page ?? 0],
      ['size', filters.size ?? 10],
      ['sortBy', filters.sortBy ?? 'scheduledDate'],
      ['direction', filters.direction ?? 'asc'],
      ['campaignId', filters.campaignId && filters.campaignId > 0 ? filters.campaignId : null],
      ['status', filters.status],
      ['platform', filters.platform],
      ['from', normalizeLocalDateTimeInput(filters.from)],
      ['to', normalizeLocalDateTimeInput(filters.to)],
    ]);
    return httpRequest<PageResponse<PublicationResponse>>(`${base}/publications${qs}`);
  },

  getCampaignPosts(campaignId: number): Promise<PublicationResponse[]> {
    return httpRequest<PublicationResponse[]>(`${base}/campaigns/${campaignId}/posts`);
  },

  scheduleUnderCampaign(
    campaignId: number,
    payload: SchedulePublicationRequest
  ): Promise<PublicationResponse> {
    return httpRequest<PublicationResponse>(`${base}/campaigns/${campaignId}/posts`, {
      method: 'POST',
      body: payload,
    });
  },

  schedulePublication(payload: SchedulePublicationRequest): Promise<PublicationResponse> {
    return httpRequest<PublicationResponse>(`${base}/publications`, {
      method: 'POST',
      body: payload,
    });
  },

  updatePublication(id: number, payload: UpdatePublicationRequest): Promise<PublicationResponse> {
    return httpRequest<PublicationResponse>(`${base}/publications/${id}`, {
      method: 'PATCH',
      body: payload,
    });
  },

  publishPublication(id: number): Promise<PublicationResponse> {
    return httpRequest<PublicationResponse>(`${base}/publications/${id}/publish`, {
      method: 'POST',
      body: {},
    });
  },

  cancelPublication(id: number): Promise<PublicationResponse> {
    return httpRequest<PublicationResponse>(`${base}/publications/${id}/cancel`, {
      method: 'PATCH',
      body: {},
    });
  },

  deletePublication(id: number): Promise<void> {
    return httpRequest<void>(`${base}/publications/${id}`, { method: 'DELETE' });
  },

  // Performance Metrics
  recordMetrics(
    publicationId: number,
    payload: PerformanceMetricRequest
  ): Promise<PerformanceMetricResponse> {
    return httpRequest<PerformanceMetricResponse>(`${base}/publications/${publicationId}/metrics`, {
      method: 'POST',
      body: payload,
    });
  },

  getMetricsByPublication(publicationId: number): Promise<PerformanceMetricResponse[]> {
    return httpRequest<PerformanceMetricResponse[]>(`${base}/publications/${publicationId}/metrics`);
  },

  updateMetrics(
    metricId: number,
    payload: PerformanceMetricRequest
  ): Promise<PerformanceMetricResponse> {
    return httpRequest<PerformanceMetricResponse>(`${base}/metrics/${metricId}`, {
      method: 'PUT',
      body: payload,
    });
  },

  deleteMetrics(metricId: number): Promise<void> {
    return httpRequest<void>(`${base}/metrics/${metricId}`, { method: 'DELETE' });
  },

  getCampaignPerformance(campaignId: number): Promise<CampaignPerformanceResponse> {
    return httpRequest<CampaignPerformanceResponse>(`${base}/campaigns/${campaignId}/performance`);
  },

  getPerformanceOverview(): Promise<MarketingPerformanceOverviewResponse> {
    return httpRequest<MarketingPerformanceOverviewResponse>(`${base}/performance/overview`);
  },
};
