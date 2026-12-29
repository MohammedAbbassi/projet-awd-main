export type Role = "ROLE_ADMIN" | "ROLE_SELLER" | "ROLE_USER" | string;

export interface Session {
  accessToken: string;
  tokenType: string;
  email: string;
  roles: Role[];
  expiresAt: number;
}

export interface AuthResponse {
  tokenType: string;
  accessToken: string;
  refreshToken?: string;
  expiresInMs: number;
  email: string;
  roles: string[];
  instance?: string;
  message?: string;
}

/** Spring Data `Page` envelope (marketing + contents). */
export interface SpringPage<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first?: boolean;
  last?: boolean;
  empty?: boolean;
}

/** Order service pagination envelope. */
export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

/* ---------------------------------------------------------------- identity */

export interface UserProfile {
  id: number;
  email: string;
  enabled: boolean;
  createdAt: string;
  firstName: string | null;
  lastName: string | null;
  phone: string | null;
  bio: string | null;
  roles: string[];
}

/* --------------------------------------------------------------- marketing */

export type CampaignStatus = "DRAFT" | "ACTIVE" | "PAUSED" | "COMPLETED" | "CANCELLED";
export type ContentType = "POST" | "IMAGE" | "STORY" | "REEL" | "VIDEO" | "CAROUSEL" | "ARTICLE";
export type PublicationStatus = "DRAFT" | "SCHEDULED" | "PUBLISHED" | "CANCELLED" | "FAILED";
export type SocialPlatform = "INSTAGRAM" | "FACEBOOK" | "TIKTOK" | "LINKEDIN" | "YOUTUBE" | "OTHER";

export interface Campaign {
  id: number;
  campaignId: number;
  storeId: number | null;
  ownerEmail: string;
  name: string;
  channel: string | null;
  objective: string | null;
  budget: number | null;
  startDate: string | null;
  endDate: string | null;
  status: CampaignStatus;
  contentsCount: number;
  publicationsCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface MarketingContent {
  id: number;
  campaignId: number;
  campaignName: string;
  title: string;
  description: string | null;
  mediaUrl: string | null;
  contentType: ContentType | null;
  createdAt: string;
  updatedAt: string;
}

export interface PerformanceMetric {
  id: number;
  publicationId: number;
  platform: SocialPlatform;
  reach: number;
  likes: number;
  comments: number;
  shares: number;
  engagementRate: number | null;
  dataSource: string;
  recordedAt: string;
  updatedAt: string;
}

export interface Publication {
  id: number;
  postId: number;
  campaignId: number;
  storeId: number | null;
  campaignName: string;
  contentId: number;
  contentTitle: string;
  contentDescription: string | null;
  mediaUrl: string | null;
  contentType: ContentType | null;
  socialAccountId: number;
  platform: SocialPlatform;
  accountName: string;
  scheduledDate: string | null;
  publishedAt: string | null;
  status: PublicationStatus;
  caption: string | null;
  lastAttemptAt: string | null;
  attemptCount: number | null;
  failureReason: string | null;
  externalPostId: string | null;
  latestMetrics: PerformanceMetric | null;
  createdAt: string;
  updatedAt: string;
}

export interface SocialAccount {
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

export interface PlatformPerformance {
  platform: SocialPlatform;
  publicationsCount: number;
  publishedCount: number;
  totalReach: number;
  totalLikes: number;
  totalComments: number;
  totalShares: number;
  engagementRate: number;
}

export interface MarketingOverview {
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
  platformBreakdown: PlatformPerformance[];
  topPublications: Publication[];
}

export interface CampaignPerformance {
  campaignId: number;
  campaignName: string;
  status: CampaignStatus;
  totalPublications: number;
  publishedCount: number;
  scheduledCount: number;
  cancelledCount: number;
  totalReach: number;
  totalLikes: number;
  totalComments: number;
  totalShares: number;
  overallEngagementRate: number;
  platformBreakdown: PlatformPerformance[];
}

/* ---------------------------------------------------------------- commerce */

export type OrderStatus = "PENDING" | "CONFIRMED" | "PROCESSING" | "SHIPPED" | "DELIVERED" | "CANCELLED";
export type DeliveryStatus = "PENDING" | "PREPARING" | "IN_TRANSIT" | "DELIVERED" | "FAILED" | "RETURNED";
export type MovementType = "IN" | "OUT" | "RESERVATION" | "RELEASE" | "ADJUSTMENT";

export interface OrderItem {
  id: number;
  productId: number;
  productName: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

export interface Delivery {
  id: number;
  orderId: number;
  orderNumber: string;
  address: string;
  city: string;
  country: string;
  deliveryDate: string | null;
  status: DeliveryStatus;
  trackingNumber: string | null;
  carrier: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Order {
  orderId: number;
  orderNumber: string;
  storeId: number | null;
  customerId: number | null;
  customerName: string;
  customerEmail: string;
  customerPhone: string | null;
  orderDate: string;
  updatedAt: string;
  total: number;
  status: OrderStatus;
  notes: string | null;
  items: OrderItem[];
  delivery: Delivery | null;
}

export interface InventoryItem {
  id: number;
  productId: number;
  storeId: number | null;
  sku: string;
  quantityAvailable: number;
  minimumQuantity: number;
  lowStock: boolean;
  unitPrice: number | null;
  updatedAt: string;
}

export interface StockMovement {
  id: number;
  productId: number;
  movementType: MovementType;
  quantity: number;
  previousQuantity: number;
  newQuantity: number;
  movementDate: string;
  reason: string | null;
  referenceId: string | null;
}

/* ------------------------------------------------------------------- store */

export interface Store {
  id: number;
  name: string;
  description: string | null;
  imageUrl: string | null;
  createdAt?: string;
}

export interface Product {
  productId: number;
  storeId: number;
  title: string;
  price: number;
  categoryId: number | null;
  status: string | null;
  description: string | null;
  imageUrl: string | null;
  createdAt: string;
}

export interface Category {
  id: number;
  name: string;
  description: string | null;
}

/* --------------------------------------------------------------- analytics */

export interface DashboardKpis {
  storeId: number | null;
  period: string;
  revenue: number;
  orders: number;
  topProducts: { productName: string; quantitySold: number; revenue: number }[];
}

export interface SalesPoint {
  period: string;
  orders: number;
  revenue: number;
}

export interface ReportAccepted {
  reportId: number;
  status: string;
}

export interface ReportKpi {
  id: number;
  name: string;
  value: number;
  unit: string;
  calculatedAt: string;
}

export interface ReportDetail {
  reportId: number;
  title: string;
  type: string;
  status: string;
  period: string;
  generatedAt: string;
  exportFormat: string;
  kpis?: ReportKpi[];
}

export interface DashboardConfig {
  id: number;
  name: string;
  storeId: number | null;
  createdAt: string;
  reportCount: number;
}

export interface Metric {
  id: number;
  name: string;
  value: number;
  unit: string;
  calculatedAt: string;
  storeId: number | null;
  reportId: number | null;
}

/* ---------------------------------------------------------------------- ai */

export type PromptType =
  | "GENERAL_CHAT"
  | "VALIDATE_IDEA"
  | "GENERATE_BRAND_NAMES"
  | "GENERATE_SLOGANS"
  | "PRODUCT_COPYWRITING"
  | "MARKETING_STRATEGY"
  | "KPI_INTERPRETATION";

export interface AiConversation {
  id: number;
  projectId: number | null;
  userEmail: string;
  title: string;
  createdAt: string;
  updatedAt: string;
}

export interface AiMessage {
  id: number;
  sender: "USER" | "ASSISTANT" | "SYSTEM";
  content: string;
  promptType: PromptType;
  createdAt: string;
}

export interface AiChatResponse {
  conversationId: number;
  reply: string;
  promptType: PromptType;
  suggestedFollowUps: string[];
}

export interface AiGenerateResponse {
  taskType: PromptType;
  topic: string;
  suggestions: string[];
  formattedOutput: string;
}

export interface AiRecommendation {
  id: number;
  projectId: number | null;
  category: string;
  title: string;
  recommendationText: string;
  impactScore: number;
  actionableLink: string | null;
  applied: boolean;
  createdAt: string;
}

/* ----------------------------------------------------------------- startup */

export type ProjectStatus = "PLANNING" | "ACTIVE" | "PAUSED" | "COMPLETED";
export type GoalTaskStatus = "TODO" | "IN_PROGRESS" | "COMPLETED";

export interface StartupProject {
  id: number;
  ownerId: number | null;
  name: string;
  description: string | null;
  category: string | null;
  status: ProjectStatus | string | null;
  createdAt: string | null;
}

export interface BusinessIdea {
  id: number;
  title: string;
  description: string | null;
  targetMarket: string | null;
  problemSolved: string | null;
  projectId: number;
}

export interface BusinessPlan {
  id: number;
  objectives: string;
  targetAudience: string | null;
  revenueModel: string | null;
  estimatedBudget: number | null;
  projectId: number;
}

export interface ProjectGoal {
  id: number;
  title: string;
  description: string | null;
  deadline: string | null;
  status: GoalTaskStatus | string | null;
  projectId: number;
}

export interface ProjectTask {
  id: number;
  title: string;
  description: string | null;
  dueDate: string | null;
  status: GoalTaskStatus | string | null;
  goalId: number;
}

/* ------------------------------------------------------------------- brand */

export type AssetType =
  | "LOGO"
  | "BANNER"
  | "ICON"
  | "FAVICON"
  | "TYPOGRAPHY"
  | "GUIDELINE";

export interface BrandAsset {
  id: number;
  assetName: string;
  assetType: AssetType;
  fileUrl: string;
  fileSize: number | null;
  mimeType: string | null;
  uploadedAt: string | null;
}

export interface Brand {
  id: number;
  projectId: number | null;
  name: string;
  slogan: string | null;
  description: string | null;
  ownerEmail: string | null;
  primaryColor: string | null;
  secondaryColor: string | null;
  accentColor: string | null;
  backgroundColor: string | null;
  fontHeading: string | null;
  fontBody: string | null;
  logoUrl: string | null;
  brandVoice: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  assets?: BrandAsset[];
}

export interface BrandIdentityKit {
  brandId: number;
  brandName: string;
  slogan: string | null;
  brandVoice: string | null;
  colorPalette: Record<string, string>;
  typography: Record<string, string>;
  assets: BrandAsset[];
}

export interface PaletteSuggestion {
  name: string;
  primary: string;
  secondary: string;
  accent: string;
  background: string;
  description: string;
}
