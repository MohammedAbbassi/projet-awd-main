import type {
  AiChatResponse,
  AiConversation,
  AiGenerateResponse,
  AiMessage,
  AiRecommendation,
  AuthResponse,
  Brand,
  BrandAsset,
  BrandIdentityKit,
  BusinessIdea,
  BusinessPlan,
  Campaign,
  CampaignPerformance,
  Category,
  DashboardConfig,
  DashboardKpis,
  Delivery,
  InventoryItem,
  MarketingContent,
  MarketingOverview,
  Metric,
  Order,
  PaletteSuggestion,
  PerformanceMetric,
  Product,
  ProjectGoal,
  ProjectTask,
  Publication,
  ReportAccepted,
  ReportDetail,
  SalesPoint,
  SocialAccount,
  StartupProject,
  StockMovement,
  Store,
  UserProfile,
} from "./types";

export const DEMO_TOKEN = "marketlab.demo.session";

interface DemoAccount {
  email: string;
  password: string;
  roles: string[];
  firstName: string;
  lastName: string;
}

export const DEMO_ACCOUNTS: DemoAccount[] = [
  {
    email: "demo@marketlab.tn",
    password: "demo1234",
    roles: ["ROLE_SELLER"],
    firstName: "Yasmine",
    lastName: "Ben Ali",
  },
  {
    email: "seller@esprit.tn",
    password: "password123",
    roles: ["ROLE_SELLER"],
    firstName: "Mehdi",
    lastName: "Trabelsi",
  },
  {
    email: "beginner@esprit.tn",
    password: "password123",
    roles: ["ROLE_USER"],
    firstName: "Salma",
    lastName: "Haddad",
  },
  {
    email: "admin@esprit.tn",
    password: "admin123",
    roles: ["ROLE_ADMIN", "ROLE_SELLER"],
    firstName: "Amine",
    lastName: "Gharbi",
  },
];

let nextId = 900;
const uid = () => ++nextId;
const nowIso = () => new Date().toISOString();
const daysAgoIso = (days: number) => new Date(Date.now() - days * 86_400_000).toISOString();
const daysAheadIso = (days: number) => new Date(Date.now() + days * 86_400_000).toISOString();

/* ------------------------------------------------------------------ state */

let profile: UserProfile = {
  id: 1,
  email: "demo@marketlab.tn",
  enabled: true,
  createdAt: daysAgoIso(120),
  firstName: "Yasmine",
  lastName: "Ben Ali",
  phone: "+216 22 450 890",
  bio: "Fondatrice de Medina Atelier — artisanat contemporain et audio de studio depuis Tunis.",
  roles: ["ROLE_SELLER"],
};

let stores: Store[] = [
  {
    id: 1,
    name: "Medina Atelier",
    description: "Textile, céramique utilitaire et éditions limitées fabriquées en Tunisie.",
    imageUrl: null,
    createdAt: daysAgoIso(95),
  },
  {
    id: 2,
    name: "Atelier Son",
    description: "Casques studio et accessoires audio expédiés partout au Maghreb.",
    imageUrl: null,
    createdAt: daysAgoIso(40),
  },
];

let categories: Category[] = [
  { id: 1, name: "Mode", description: "Tissus, foulards et prêt-à-porter" },
  { id: 2, name: "Maison", description: "Céramique, bougies et art de la table" },
  { id: 3, name: "Électronique", description: "Audio et accessoires nomades" },
];

let products: Product[] = [
  {
    productId: 101,
    storeId: 1,
    title: "Tissu tissé de Kairouan",
    price: 240,
    categoryId: 1,
    status: "ACTIVE",
    description: "Coton peigné tissé main, finitions frangées naturelles.",
    imageUrl: null,
    createdAt: daysAgoIso(52),
  },
  {
    productId: 102,
    storeId: 1,
    title: "Huile d'olive bio 750ml",
    price: 62,
    categoryId: 2,
    status: "ACTIVE",
    description: "Récolte précoce du Cap Bon, première pression à froid.",
    imageUrl: null,
    createdAt: daysAgoIso(41),
  },
  {
    productId: 103,
    storeId: 1,
    title: "Carafe céramique Nabeul",
    price: 135,
    categoryId: 2,
    status: "ACTIVE",
    description: "Grès émaillé mat, tourné à la main en petite série.",
    imageUrl: null,
    createdAt: daysAgoIso(29),
  },
  {
    productId: 104,
    storeId: 1,
    title: "Casque Kora Studio ANC",
    price: 489,
    categoryId: 3,
    status: "ACTIVE",
    description: "Réduction de bruit active, finition aluminium émeraude, autonomie 42h.",
    imageUrl: null,
    createdAt: daysAgoIso(12),
  },
];

let inventory: InventoryItem[] = [
  { id: 1, productId: 101, storeId: 1, sku: "MED-TIS-01", quantityAvailable: 28, minimumQuantity: 10, lowStock: false, unitPrice: 240, updatedAt: daysAgoIso(1) },
  { id: 2, productId: 102, storeId: 1, sku: "MED-HUI-02", quantityAvailable: 6, minimumQuantity: 12, lowStock: true, unitPrice: 62, updatedAt: daysAgoIso(1) },
  { id: 3, productId: 103, storeId: 1, sku: "MED-CER-03", quantityAvailable: 4, minimumQuantity: 8, lowStock: true, unitPrice: 135, updatedAt: daysAgoIso(2) },
  { id: 4, productId: 104, storeId: 1, sku: "SON-KOR-04", quantityAvailable: 14, minimumQuantity: 5, lowStock: false, unitPrice: 489, updatedAt: nowIso() },
];

let movements: StockMovement[] = [
  { id: 1, productId: 104, movementType: "IN", quantity: 20, previousQuantity: 0, newQuantity: 20, movementDate: daysAgoIso(12), reason: "Réception fournisseur", referenceId: "PO-204" },
  { id: 2, productId: 104, movementType: "OUT", quantity: 6, previousQuantity: 20, newQuantity: 14, movementDate: daysAgoIso(2), reason: "Expéditions clients", referenceId: "BATCH-88" },
  { id: 3, productId: 102, movementType: "OUT", quantity: 10, previousQuantity: 16, newQuantity: 6, movementDate: daysAgoIso(1), reason: "Commandes web", referenceId: "BATCH-91" },
];

let orders: Order[] = [
  {
    orderId: 1042,
    orderNumber: "ML-1042",
    storeId: 1,
    customerId: 11,
    customerName: "Nadia Ben Youssef",
    customerEmail: "nadia@example.tn",
    customerPhone: "+216 54 112 334",
    orderDate: daysAgoIso(1),
    updatedAt: daysAgoIso(0),
    total: 720,
    status: "SHIPPED",
    notes: "Livraison avant 18h",
    items: [{ id: 1, productId: 101, productName: "Tissu tissé de Kairouan", quantity: 3, unitPrice: 240, subtotal: 720 }],
    delivery: {
      id: 1,
      orderId: 1042,
      orderNumber: "ML-1042",
      address: "18 Rue du Lac",
      city: "Tunis",
      country: "Tunisie",
      deliveryDate: daysAheadIso(1),
      status: "IN_TRANSIT",
      trackingNumber: "TN-884210",
      carrier: "Aramex",
      createdAt: daysAgoIso(1),
      updatedAt: nowIso(),
    },
  },
  {
    orderId: 1041,
    orderNumber: "ML-1041",
    storeId: 1,
    customerId: 12,
    customerName: "Mehdi Khelifi",
    customerEmail: "mehdi@example.tn",
    customerPhone: "+216 29 884 120",
    orderDate: daysAgoIso(2),
    updatedAt: daysAgoIso(1),
    total: 489,
    status: "PROCESSING",
    notes: null,
    items: [{ id: 2, productId: 104, productName: "Casque Kora Studio ANC", quantity: 1, unitPrice: 489, subtotal: 489 }],
    delivery: {
      id: 2,
      orderId: 1041,
      orderNumber: "ML-1041",
      address: "42 Av. Habib Bourguiba",
      city: "Sousse",
      country: "Tunisie",
      deliveryDate: daysAheadIso(2),
      status: "PREPARING",
      trackingNumber: "TN-884192",
      carrier: "First Delivery",
      createdAt: daysAgoIso(2),
      updatedAt: daysAgoIso(1),
    },
  },
  {
    orderId: 1040,
    orderNumber: "ML-1040",
    storeId: 1,
    customerId: 13,
    customerName: "Salma Tounsi",
    customerEmail: "salma@example.tn",
    customerPhone: "+216 98 201 445",
    orderDate: daysAgoIso(3),
    updatedAt: daysAgoIso(1),
    total: 405,
    status: "DELIVERED",
    notes: null,
    items: [{ id: 3, productId: 103, productName: "Carafe céramique Nabeul", quantity: 3, unitPrice: 135, subtotal: 405 }],
    delivery: {
      id: 3,
      orderId: 1040,
      orderNumber: "ML-1040",
      address: "7 Rue de Marseille",
      city: "Sfax",
      country: "Tunisie",
      deliveryDate: daysAgoIso(1),
      status: "DELIVERED",
      trackingNumber: "TN-884101",
      carrier: "First Delivery",
      createdAt: daysAgoIso(3),
      updatedAt: daysAgoIso(1),
    },
  },
  {
    orderId: 1039,
    orderNumber: "ML-1039",
    storeId: 1,
    customerId: 14,
    customerName: "Karim Mansouri",
    customerEmail: "karim@example.dz",
    customerPhone: "+213 55 340 219",
    orderDate: daysAgoIso(5),
    updatedAt: daysAgoIso(4),
    total: 186,
    status: "CONFIRMED",
    notes: "Emballage cadeau",
    items: [{ id: 4, productId: 102, productName: "Huile d'olive bio 750ml", quantity: 3, unitPrice: 62, subtotal: 186 }],
    delivery: null,
  },
];

let socialAccounts: SocialAccount[] = [
  { id: 1, storeId: 1, ownerEmail: "demo@marketlab.tn", platform: "INSTAGRAM", accountName: "Medina Atelier", accountHandle: "@medina.atelier", connected: true, connectedAt: daysAgoIso(60), disconnectedAt: null },
  { id: 2, storeId: 1, ownerEmail: "demo@marketlab.tn", platform: "TIKTOK", accountName: "Medina Studio", accountHandle: "@medinastudio.tn", connected: true, connectedAt: daysAgoIso(34), disconnectedAt: null },
  { id: 3, storeId: 1, ownerEmail: "demo@marketlab.tn", platform: "FACEBOOK", accountName: "Medina Atelier Officiel", accountHandle: "fb.com/medinaatelier", connected: false, connectedAt: null, disconnectedAt: daysAgoIso(10) },
];

let campaigns: Campaign[] = [
  {
    id: 1,
    campaignId: 1,
    storeId: 1,
    ownerEmail: "demo@marketlab.tn",
    name: "Lancement Kora Studio",
    channel: "Instagram & TikTok",
    objective: "Générer 120 précommandes sur 14 jours",
    budget: 3500,
    startDate: daysAgoIso(7),
    endDate: daysAheadIso(14),
    status: "ACTIVE",
    contentsCount: 2,
    publicationsCount: 2,
    createdAt: daysAgoIso(10),
    updatedAt: daysAgoIso(1),
  },
  {
    id: 2,
    campaignId: 2,
    storeId: 1,
    ownerEmail: "demo@marketlab.tn",
    name: "Édition artisanale Hiver",
    channel: "Instagram",
    objective: "Mettre en avant la céramique de Nabeul et le tissage",
    budget: 1800,
    startDate: daysAgoIso(20),
    endDate: daysAheadIso(5),
    status: "ACTIVE",
    contentsCount: 1,
    publicationsCount: 1,
    createdAt: daysAgoIso(22),
    updatedAt: daysAgoIso(2),
  },
];

let contents: MarketingContent[] = [
  { id: 1, campaignId: 1, campaignName: "Lancement Kora Studio", title: "Teaser finition Émeraude", description: "Plan serré sur l'aluminium anodisé et la réduction active.", mediaUrl: null, contentType: "REEL", createdAt: daysAgoIso(5), updatedAt: daysAgoIso(2) },
  { id: 2, campaignId: 1, campaignName: "Lancement Kora Studio", title: "Carrousel caractéristiques", description: "Autonomie 42h, confort mémoire de forme et garantie 2 ans.", mediaUrl: null, contentType: "CAROUSEL", createdAt: daysAgoIso(4), updatedAt: daysAgoIso(1) },
  { id: 3, campaignId: 2, campaignName: "Édition artisanale Hiver", title: "Coulisses atelier Nabeul", description: "Série photo du tournage et de l'émaillage.", mediaUrl: null, contentType: "POST", createdAt: daysAgoIso(12), updatedAt: daysAgoIso(3) },
];

let metricsList: PerformanceMetric[] = [
  { id: 1, publicationId: 1, platform: "INSTAGRAM", reach: 28400, likes: 1920, comments: 146, shares: 280, engagementRate: 8.26, dataSource: "DEMO", recordedAt: daysAgoIso(1), updatedAt: daysAgoIso(1) },
  { id: 2, publicationId: 2, platform: "TIKTOK", reach: 19800, likes: 1410, comments: 92, shares: 210, engagementRate: 8.65, dataSource: "DEMO", recordedAt: daysAgoIso(1), updatedAt: daysAgoIso(1) },
];

let publications: Publication[] = [
  {
    id: 1,
    postId: 1,
    campaignId: 1,
    storeId: 1,
    campaignName: "Lancement Kora Studio",
    contentId: 1,
    contentTitle: "Teaser finition Émeraude",
    contentDescription: "Plan serré sur l'aluminium anodisé.",
    mediaUrl: null,
    contentType: "REEL",
    socialAccountId: 1,
    platform: "INSTAGRAM",
    accountName: "Medina Atelier",
    scheduledDate: daysAgoIso(2),
    publishedAt: daysAgoIso(2),
    status: "PUBLISHED",
    caption: "Le silence, façonné en aluminium anodisé émeraude. Disponible dès maintenant.",
    lastAttemptAt: daysAgoIso(2),
    attemptCount: 1,
    failureReason: null,
    externalPostId: "ig-demo-1",
    latestMetrics: metricsList[0],
    createdAt: daysAgoIso(5),
    updatedAt: daysAgoIso(2),
  },
  {
    id: 2,
    postId: 2,
    campaignId: 1,
    storeId: 1,
    campaignName: "Lancement Kora Studio",
    contentId: 2,
    contentTitle: "Carrousel caractéristiques",
    contentDescription: "Autonomie 42h, confort mémoire de forme.",
    mediaUrl: null,
    contentType: "CAROUSEL",
    socialAccountId: 2,
    platform: "TIKTOK",
    accountName: "Medina Studio",
    scheduledDate: daysAheadIso(1),
    publishedAt: null,
    status: "SCHEDULED",
    caption: "42 heures d'écoute sans recharge. Test complet demain.",
    lastAttemptAt: null,
    attemptCount: 0,
    failureReason: null,
    externalPostId: null,
    latestMetrics: metricsList[1],
    createdAt: daysAgoIso(3),
    updatedAt: daysAgoIso(1),
  },
  {
    id: 3,
    postId: 3,
    campaignId: 2,
    storeId: 1,
    campaignName: "Édition artisanale Hiver",
    contentId: 3,
    contentTitle: "Coulisses atelier Nabeul",
    contentDescription: "Série photo du tournage.",
    mediaUrl: null,
    contentType: "POST",
    socialAccountId: 1,
    platform: "INSTAGRAM",
    accountName: "Medina Atelier",
    scheduledDate: daysAheadIso(3),
    publishedAt: null,
    status: "DRAFT",
    caption: "Chaque carafe demande deux jours de séchage avant la cuisson.",
    lastAttemptAt: null,
    attemptCount: 0,
    failureReason: null,
    externalPostId: null,
    latestMetrics: null,
    createdAt: daysAgoIso(4),
    updatedAt: daysAgoIso(2),
  },
];

let projects: StartupProject[] = [
  {
    id: 1,
    ownerId: 1,
    name: "Kora Audio Maghreb",
    description: "Marque directe-au-consommateur de casques sans fil et accessoires studio.",
    category: "Hardware & Audio",
    status: "ACTIVE",
    createdAt: daysAgoIso(30),
  },
  {
    id: 2,
    ownerId: 1,
    name: "Medina Home",
    description: "Collection capsule d'objets utilitaires fabriqués par des artisans locaux.",
    category: "E-commerce",
    status: "PLANNING",
    createdAt: daysAgoIso(10),
  },
];

let ideas: BusinessIdea[] = [
  { id: 1, projectId: 1, title: "Edition limitée Vert Émeraude", description: "Série numérotée à 200 exemplaires pour le lancement.", targetMarket: "Créateurs et télétravailleurs (20–40 ans)", problemSolved: "Casques audio génériques sans identité locale ni SAV rapide." },
  { id: 2, projectId: 1, title: "Livraison 24h Grand Tunis", description: "Partenariat avec transporteur express local et paiement à la livraison.", targetMarket: "Clients urbains Tunis, Ariana, La Marsa", problemSolved: "Délais d'importation longs et frais de douane imprévisibles." },
];

let plans: Record<number, BusinessPlan> = {
  1: {
    id: 1,
    projectId: 1,
    objectives: "Atteindre 500 unités vendues sur les 6 premiers mois avec un taux de retour inférieur à 3 %.",
    targetAudience: "Étudiants, freelances, monteurs vidéo et passionnés d'audio au Maghreb",
    revenueModel: "Vente directe e-commerce + accessoires (coussinets, étuis)",
    estimatedBudget: 45000,
  },
};

let goals: ProjectGoal[] = [
  { id: 1, projectId: 1, title: "Lancer la boutique officielle", description: "Mettre en ligne fiches produit, visuels studio et paiement.", deadline: daysAheadIso(12).slice(0, 10), status: "IN_PROGRESS" },
  { id: 2, projectId: 1, title: "Valider les 50 premiers avis", description: "Suivre la satisfaction client post-livraison.", deadline: daysAheadIso(40).slice(0, 10), status: "TODO" },
  { id: 3, projectId: 1, title: "Finaliser le packaging", description: "Valider le coffret cartonné recyclable.", deadline: daysAgoIso(4).slice(0, 10), status: "COMPLETED" },
];

let tasks: ProjectTask[] = [
  { id: 1, goalId: 1, title: "Importer les visuels studio haute définition", description: "Fond sombre et fond clair pour chaque fiche.", dueDate: daysAheadIso(4).slice(0, 10), status: "COMPLETED" },
  { id: 2, goalId: 1, title: "Configurer les tarifs de livraison", description: "Grille Tunis, Sahel, Sud et international.", dueDate: daysAheadIso(7).slice(0, 10), status: "IN_PROGRESS" },
  { id: 3, goalId: 1, title: "Programmer la séquence Instagram", description: "Teaser + carrousel + lancement.", dueDate: daysAheadIso(10).slice(0, 10), status: "TODO" },
  { id: 4, goalId: 2, title: "Préparer l'email post-achat", description: "Envoi automatique 5 jours après livraison.", dueDate: daysAheadIso(20).slice(0, 10), status: "TODO" },
];

let brands: Brand[] = [
  {
    id: 1,
    projectId: 1,
    name: "Medina Atelier",
    slogan: "L'artisanat utile, pensé pour aujourd'hui.",
    description: "Une identité sobre et chaleureuse reliant savoir-faire tunisien et exigence contemporaine.",
    ownerEmail: "demo@marketlab.tn",
    primaryColor: "#0F5E4D",
    secondaryColor: "#1D3557",
    accentColor: "#34D399",
    backgroundColor: "#F4F7F6",
    fontHeading: "Schibsted Grotesk",
    fontBody: "Golos Text",
    logoUrl: null,
    brandVoice: "Chaleureux, clair, contemporain",
    createdAt: daysAgoIso(45),
    updatedAt: daysAgoIso(2),
  },
];

let brandAssets: (BrandAsset & { brandId: number })[] = [
  { id: 1, brandId: 1, assetName: "Logo principal (clair)", assetType: "LOGO", fileUrl: "https://marketlab.tn/assets/medina-logo-light.svg", fileSize: 18400, mimeType: "image/svg+xml", uploadedAt: daysAgoIso(20) },
  { id: 2, brandId: 1, assetName: "Bannière collection hiver", assetType: "BANNER", fileUrl: "https://marketlab.tn/assets/medina-banner-winter.png", fileSize: 482000, mimeType: "image/png", uploadedAt: daysAgoIso(8) },
];

const PALETTES: PaletteSuggestion[] = [
  { name: "Carthage Deep Blue & Gold", primary: "#1D3557", secondary: "#457B9D", accent: "#E63946", background: "#F1FAEE", description: "Inspirée de la mer Méditerranée et du patrimoine tunisien" },
  { name: "Marrakech Terracotta & Olive", primary: "#C85A32", secondary: "#E29578", accent: "#83C5BE", background: "#FFDDD2", description: "Chaleur de l'artisanat et des tons terre cuite" },
  { name: "Atlas Modern Tech", primary: "#0F172A", secondary: "#2563EB", accent: "#38BDF8", background: "#F8FAFC", description: "Palette SaaS épurée et haute performance" },
];

let conversations: AiConversation[] = [
  { id: 1, projectId: 1, userEmail: "demo@marketlab.tn", title: "Positionnement lancement Kora Studio", createdAt: daysAgoIso(3), updatedAt: daysAgoIso(1) },
];

let messagesByConv: Record<number, AiMessage[]> = {
  1: [
    { id: 1, sender: "USER", content: "Propose un angle court pour lancer le casque Kora Studio ANC en Tunisie.", promptType: "MARKETING_STRATEGY", createdAt: daysAgoIso(3) },
    { id: 2, sender: "ASSISTANT", content: "Misez sur trois preuves concrètes : le silence immédiat dans les transports, l'aluminium anodisé émeraude qui sort des plastiques noirs classiques, et la livraison 24h avec garantie locale de 2 ans.", promptType: "MARKETING_STRATEGY", createdAt: daysAgoIso(3) },
  ],
};

let recommendations: AiRecommendation[] = [
  { id: 1, projectId: 1, category: "MARKETING", title: "Transformer la démo audio en Reel 15s", recommendationText: "Les vidéos courtes montrant la réduction de bruit en environnement réel doublent le taux d'enregistrement sur Instagram.", impactScore: 9, actionableLink: "/app/publications", applied: false, createdAt: daysAgoIso(2) },
  { id: 2, projectId: 1, category: "STOCK", title: "Réapprovisionner l'huile d'olive et les carafes", recommendationText: "Deux références passent sous votre seuil minimum cette semaine. Planifiez une commande fournisseur pour éviter la rupture.", impactScore: 8, actionableLink: "/app/inventory", applied: false, createdAt: daysAgoIso(1) },
];

let reports: Record<number, ReportDetail> = {
  1: {
    reportId: 1,
    title: "Rapport SALES (MONTHLY)",
    type: "SALES",
    status: "COMPLETED",
    period: "MONTHLY",
    generatedAt: daysAgoIso(2),
    exportFormat: "PDF",
    kpis: [
      { id: 1, name: "TOTAL_REVENUE", value: 128400, unit: "TND", calculatedAt: daysAgoIso(2) },
      { id: 2, name: "TOTAL_ORDERS", value: 312, unit: "orders", calculatedAt: daysAgoIso(2) },
    ],
  },
};

let dashboards: DashboardConfig[] = [
  { id: 1, name: "Boutique Kairouan", storeId: 1, createdAt: daysAgoIso(4), reportCount: 1 },
];

let metrics: Metric[] = [
  { id: 1, name: "TOTAL_REVENUE", value: 128400, unit: "TND", calculatedAt: daysAgoIso(1), storeId: 1, reportId: null },
  { id: 2, name: "TOTAL_ORDERS", value: 312, unit: "orders", calculatedAt: daysAgoIso(1), storeId: 1, reportId: null },
];

/* ---------------------------------------------------------------- helpers */

export function buildDemoAuthResponse(account: DemoAccount): AuthResponse {
  profile = {
    ...profile,
    email: account.email,
    firstName: account.firstName,
    lastName: account.lastName,
    roles: account.roles,
  };
  return {
    tokenType: "Bearer",
    accessToken: DEMO_TOKEN,
    expiresInMs: 24 * 60 * 60 * 1000,
    email: account.email,
    roles: account.roles,
    message: "Session de démonstration locale active",
  };
}

export function isInstantDemoLogin(email: string, password: string): AuthResponse | null {
  const normalized = email.trim().toLowerCase();
  const demo = DEMO_ACCOUNTS[0];
  if (normalized === demo.email && password === demo.password) {
    return buildDemoAuthResponse(demo);
  }
  return null;
}

export function fallbackDemoAuth(email: string, password: string): AuthResponse | null {
  const normalized = email.trim().toLowerCase();
  const match = DEMO_ACCOUNTS.find((a) => a.email === normalized && a.password === password);
  return match ? buildDemoAuthResponse(match) : null;
}

export function buildFallbackRegisterAuth(payload: Record<string, unknown>): AuthResponse {
  const email = typeof payload.email === "string" ? payload.email : "marchand@marketlab.tn";
  const firstName = typeof payload.firstName === "string" ? payload.firstName : "Nouveau";
  const lastName = typeof payload.lastName === "string" ? payload.lastName : "Marchand";
  const role = typeof payload.role === "string" ? payload.role : "ROLE_SELLER";
  profile = {
    ...profile,
    email,
    firstName,
    lastName,
    phone: typeof payload.phone === "string" ? payload.phone : null,
    roles: [role],
  };
  return {
    tokenType: "Bearer",
    accessToken: DEMO_TOKEN,
    expiresInMs: 24 * 60 * 60 * 1000,
    email,
    roles: [role],
    message: "Compte de démonstration créé localement",
  };
}

function springPage<T>(items: T[]) {
  return {
    content: items,
    totalElements: items.length,
    totalPages: Math.max(1, Math.ceil(items.length / 20)),
    number: 0,
    size: 20,
    first: true,
    last: true,
    empty: items.length === 0,
  };
}

function paged<T>(items: T[]) {
  return {
    content: items,
    page: 0,
    size: 20,
    totalElements: items.length,
    totalPages: Math.max(1, Math.ceil(items.length / 20)),
    last: true,
  };
}

function buildOverview(): MarketingOverview {
  const totalReach = metricsList.reduce((acc, m) => acc + m.reach, 0);
  const totalLikes = metricsList.reduce((acc, m) => acc + m.likes, 0);
  const totalComments = metricsList.reduce((acc, m) => acc + m.comments, 0);
  const totalShares = metricsList.reduce((acc, m) => acc + m.shares, 0);
  return {
    totalCampaigns: campaigns.length,
    activeCampaigns: campaigns.filter((c) => c.status === "ACTIVE").length,
    connectedSocialAccounts: socialAccounts.filter((a) => a.connected).length,
    totalPublications: publications.length,
    publishedPublications: publications.filter((p) => p.status === "PUBLISHED").length,
    scheduledPublications: publications.filter((p) => p.status === "SCHEDULED").length,
    totalReach,
    totalLikes,
    totalComments,
    totalShares,
    overallEngagementRate: 8.42,
    platformBreakdown: [
      { platform: "INSTAGRAM", publicationsCount: 2, publishedCount: 1, totalReach: 28400, totalLikes: 1920, totalComments: 146, totalShares: 280, engagementRate: 8.26 },
      { platform: "TIKTOK", publicationsCount: 1, publishedCount: 0, totalReach: 19800, totalLikes: 1410, totalComments: 92, totalShares: 210, engagementRate: 8.65 },
    ],
    topPublications: publications.slice(0, 3),
  };
}

/* ---------------------------------------------------------------- router */

export async function handleDemoRequest<T>(
  rawPath: string,
  method: string,
  body?: unknown,
): Promise<T> {
  const url = new URL(rawPath.startsWith("/") ? rawPath : `/${rawPath}`, "http://demo.local");
  const p = url.pathname;
  const m = method.toUpperCase();
  const data = (body && typeof body === "object" ? body : {}) as Record<string, unknown>;

  // Tiny latency so loading states feel natural
  await new Promise((resolve) => setTimeout(resolve, 120));

  // Identity
  if (p === "/api/v1/users" && m === "GET") {
    const users: UserProfile[] = DEMO_ACCOUNTS.map((account, index) => ({
      id: index + 1,
      email: account.email,
      enabled: true,
      createdAt: daysAgoIso(120 - index * 21),
      firstName: account.firstName,
      lastName: account.lastName,
      phone: null,
      bio: null,
      roles: [...account.roles],
    }));
    return users as T;
  }
  if (p === "/api/v1/users/me") {
    if (m === "PUT" || m === "PATCH") {
      profile = { ...profile, ...data, roles: profile.roles };
    }
    return profile as T;
  }

  // Analytics
  if (p === "/analytics/dashboard") {
    const kpis: DashboardKpis = {
      storeId: 1,
      period: url.searchParams.get("period") ?? "MONTH",
      revenue: 128400,
      orders: 312,
      topProducts: [
        { productName: "Casque Kora Studio ANC", quantitySold: 94, revenue: 45966 },
        { productName: "Tissu tissé de Kairouan", quantitySold: 142, revenue: 34080 },
        { productName: "Carafe céramique Nabeul", quantitySold: 118, revenue: 15930 },
      ],
    };
    return kpis as T;
  }
  if (p === "/analytics/sales") {
    const points: SalesPoint[] = [
      { period: "S-5", orders: 42, revenue: 16800 },
      { period: "S-4", orders: 48, revenue: 19400 },
      { period: "S-3", orders: 51, revenue: 21100 },
      { period: "S-2", orders: 56, revenue: 22900 },
      { period: "S-1", orders: 61, revenue: 25600 },
      { period: "Actuel", orders: 54, revenue: 22600 },
    ];
    return points as T;
  }
  if (p === "/reports") {
    if (m === "POST") {
      const id = uid();
      reports[id] = {
        reportId: id,
        title: `Rapport ${String(data.type ?? "SUMMARY")} (${String(data.period ?? "MONTHLY")})`,
        type: String(data.type ?? "SUMMARY"),
        status: "COMPLETED",
        period: String(data.period ?? "MONTHLY"),
        generatedAt: nowIso(),
        exportFormat: String(data.exportFormat ?? "PDF"),
        kpis: [
          { id: 1, name: "TOTAL_REVENUE", value: 128400, unit: "TND", calculatedAt: nowIso() },
          { id: 2, name: "TOTAL_ORDERS", value: 312, unit: "orders", calculatedAt: nowIso() },
          { id: 3, name: "TOTAL_USERS", value: 48, unit: "users", calculatedAt: nowIso() },
          { id: 4, name: "TOTAL_PROJECTS", value: 12, unit: "projects", calculatedAt: nowIso() },
        ],
      };
      return { reportId: id, status: "PROCESSING" } as ReportAccepted as T;
    }
    const status = url.searchParams.get("status");
    const type = url.searchParams.get("type");
    return Object.values(reports)
      .filter((item) => !status || item.status === status)
      .filter((item) => !type || item.type === type)
      .sort((a, b) => b.reportId - a.reportId) as T;
  }
  let match = p.match(/^\/reports\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      delete reports[id];
      return undefined as T;
    }
    if (m === "PUT") {
      reports[id] = {
        ...reports[id],
        ...(data as Partial<ReportDetail>),
        reportId: id,
      } as ReportDetail;
      return reports[id] as T;
    }
    return reports[id] as T;
  }

  // Dashboards CRUD
  if (p === "/dashboards") {
    if (m === "POST") {
      const created: DashboardConfig = {
        id: uid(),
        name: String(data.name ?? "Tableau de bord"),
        storeId:
          data.storeId !== undefined && data.storeId !== null && data.storeId !== ""
            ? Number(data.storeId)
            : null,
        createdAt: nowIso(),
        reportCount: 0,
      };
      dashboards = [created, ...dashboards];
      return created as T;
    }
    return dashboards as T;
  }
  match = p.match(/^\/dashboards\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      dashboards = dashboards.filter((item) => item.id !== id);
      return undefined as T;
    }
    if (m === "PUT") {
      dashboards = dashboards.map((item) =>
        item.id === id
          ? {
              ...item,
              name: String(data.name ?? item.name),
              storeId:
                data.storeId !== undefined && data.storeId !== null && data.storeId !== ""
                  ? Number(data.storeId)
                  : null,
            }
          : item,
      );
      return dashboards.find((item) => item.id === id) as T;
    }
    return dashboards.find((item) => item.id === id) as T;
  }

  // Metrics CRUD
  if (p === "/metrics") {
    if (m === "POST") {
      const created: Metric = {
        id: uid(),
        name: String(data.name ?? "KPI"),
        value: Number(data.value ?? 0),
        unit: String(data.unit ?? ""),
        calculatedAt: nowIso(),
        storeId:
          data.storeId !== undefined && data.storeId !== null && data.storeId !== ""
            ? Number(data.storeId)
            : null,
        reportId:
          data.reportId !== undefined && data.reportId !== null && data.reportId !== ""
            ? Number(data.reportId)
            : null,
      };
      metrics = [...metrics, created];
      return created as T;
    }
    const storeId = url.searchParams.get("storeId");
    const reportId = url.searchParams.get("reportId");
    return metrics
      .filter((item) => !reportId || item.reportId === Number(reportId))
      .filter((item) => !storeId || item.storeId === Number(storeId)) as T;
  }
  match = p.match(/^\/metrics\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      metrics = metrics.filter((item) => item.id !== id);
      return undefined as T;
    }
    if (m === "PUT") {
      metrics = metrics.map((item) =>
        item.id === id
          ? {
              ...item,
              name: String(data.name ?? item.name),
              value: Number(data.value ?? item.value),
              unit: String(data.unit ?? item.unit),
              storeId:
                data.storeId !== undefined && data.storeId !== null && data.storeId !== ""
                  ? Number(data.storeId)
                  : null,
              reportId:
                data.reportId !== undefined && data.reportId !== null && data.reportId !== ""
                  ? Number(data.reportId)
                  : null,
              calculatedAt: nowIso(),
            }
          : item,
      );
      return metrics.find((item) => item.id === id) as T;
    }
    return metrics.find((item) => item.id === id) as T;
  }

  // Stores, Products, Categories
  if (p === "/stores") {
    if (m === "POST") {
      const created: Store = {
        id: uid(),
        name: String(data.name ?? "Nouvelle boutique"),
        description: (data.description as string | null) ?? null,
        imageUrl: (data.imageUrl as string | null) ?? null,
        createdAt: nowIso(),
      };
      stores = [created, ...stores];
      return created as T;
    }
    return stores as T;
  }
  match = p.match(/^\/stores\/(\d+)\/products$/);
  if (match) {
    const storeId = Number(match[1]);
    if (m === "POST") {
      const created: Product = {
        productId: uid(),
        storeId,
        title: String(data.title ?? "Produit"),
        price: Number(data.price ?? 0),
        categoryId: data.categoryId ? Number(data.categoryId) : null,
        status: String(data.status ?? "ACTIVE"),
        description: (data.description as string | null) ?? null,
        imageUrl: (data.imageUrl as string | null) ?? null,
        createdAt: nowIso(),
      };
      products = [created, ...products];
      return created as T;
    }
    return products.filter((item) => item.storeId === storeId) as T;
  }
  match = p.match(/^\/products\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      products = products.filter((item) => item.productId !== id);
      return undefined as T;
    }
    if (m === "PUT") {
      products = products.map((item) =>
        item.productId === id ? { ...item, ...data, productId: id } : item,
      );
      return products.find((item) => item.productId === id) as T;
    }
  }
  match = p.match(/^\/stores\/(\d+)\/categories$/);
  if (match) {
    if (m === "POST") {
      const created: Category = {
        id: uid(),
        name: String(data.name ?? "Catégorie"),
        description: (data.description as string | null) ?? null,
      };
      categories = [...categories, created];
      return created as T;
    }
    return categories as T;
  }

  // Orders & Deliveries
  if (p === "/api/v1/orders") {
    if (m === "POST") {
      const items = Array.isArray(data.items)
        ? (data.items as { productId: number; quantity: number; unitPrice: number }[]).map((it, idx) => ({
            id: idx + 1,
            productId: it.productId,
            productName: products.find((pr) => pr.productId === it.productId)?.title ?? `Produit #${it.productId}`,
            quantity: it.quantity,
            unitPrice: it.unitPrice,
            subtotal: it.quantity * it.unitPrice,
          }))
        : [];
      const orderId = uid();
      const created: Order = {
        orderId,
        orderNumber: `ML-${orderId}`,
        storeId: 1,
        customerId: null,
        customerName: String(data.customerName ?? "Client"),
        customerEmail: String(data.customerEmail ?? "client@example.tn"),
        customerPhone: (data.customerPhone as string | null) ?? null,
        orderDate: nowIso(),
        updatedAt: nowIso(),
        total: items.reduce((s, i) => s + i.subtotal, 0),
        status: "PENDING",
        notes: (data.notes as string | null) ?? null,
        items,
        delivery: null,
      };
      orders = [created, ...orders];
      return created as T;
    }
    return paged(orders) as T;
  }
  match = p.match(/^\/api\/v1\/orders\/(\d+)\/status$/);
  if (match) {
    const id = Number(match[1]);
    orders = orders.map((o) => (o.orderId === id ? { ...o, status: String(data.status ?? o.status) as Order["status"], updatedAt: nowIso() } : o));
    return orders.find((o) => o.orderId === id) as T;
  }
  match = p.match(/^\/api\/v1\/orders\/(\d+)\/cancel$/);
  if (match) {
    const id = Number(match[1]);
    orders = orders.map((o) => (o.orderId === id ? { ...o, status: "CANCELLED", updatedAt: nowIso() } : o));
    return orders.find((o) => o.orderId === id) as T;
  }
  match = p.match(/^\/api\/v1\/orders\/(\d+)\/delivery$/);
  if (match) {
    const id = Number(match[1]);
    const order = orders.find((o) => o.orderId === id);
    const created: Delivery = {
      id: uid(),
      orderId: id,
      orderNumber: order?.orderNumber ?? `ML-${id}`,
      address: String(data.address ?? ""),
      city: String(data.city ?? "Tunis"),
      country: String(data.country ?? "Tunisie"),
      deliveryDate: (data.deliveryDate as string | null) ?? null,
      status: "PENDING",
      trackingNumber: `TN-${uid()}`,
      carrier: (data.carrier as string | null) ?? "First Delivery",
      createdAt: nowIso(),
      updatedAt: nowIso(),
    };
    orders = orders.map((o) => (o.orderId === id ? { ...o, delivery: created } : o));
    return created as T;
  }
  if (p === "/api/v1/deliveries") {
    const allDeliveries = orders.map((o) => o.delivery).filter((d): d is Delivery => Boolean(d));
    return paged(allDeliveries) as T;
  }
  match = p.match(/^\/api\/v1\/deliveries\/(\d+)\/status$/);
  if (match) {
    const id = Number(match[1]);
    let updated: Delivery | undefined;
    orders = orders.map((o) => {
      if (o.delivery?.id === id) {
        updated = { ...o.delivery, status: String(data.status ?? o.delivery.status) as Delivery["status"], updatedAt: nowIso() };
        return { ...o, delivery: updated };
      }
      return o;
    });
    return updated as T;
  }

  // Inventory
  if (p === "/api/v1/inventory") {
    if (m === "POST") {
      const qty = Number(data.quantityAvailable ?? 0);
      const min = Number(data.minimumQuantity ?? 5);
      const created: InventoryItem = {
        id: uid(),
        productId: Number(data.productId ?? 101),
        storeId: 1,
        sku: String(data.sku ?? `SKU-${uid()}`),
        quantityAvailable: qty,
        minimumQuantity: min,
        lowStock: qty <= min,
        unitPrice: data.unitPrice ? Number(data.unitPrice) : null,
        updatedAt: nowIso(),
      };
      inventory = [created, ...inventory];
      return created as T;
    }
    return paged(inventory) as T;
  }
  if (p === "/api/v1/inventory/low-stock") {
    return inventory.filter((item) => item.lowStock) as T;
  }
  if (p === "/api/v1/inventory/movements") {
    return paged(movements) as T;
  }
  match = p.match(/^\/api\/v1\/inventory\/(\d+)\/movements$/);
  if (match) {
    const productId = Number(match[1]);
    return movements.filter((mv) => mv.productId === productId) as T;
  }
  match = p.match(/^\/api\/v1\/inventory\/(\d+)\/(in|out)$/);
  if (match) {
    const productId = Number(match[1]);
    const dir = match[2];
    const qty = Number(data.quantity ?? 1);
    const item = inventory.find((i) => i.productId === productId);
    const prev = item?.quantityAvailable ?? 0;
    const next = dir === "in" ? prev + qty : Math.max(0, prev - qty);
    if (item) {
      inventory = inventory.map((i) =>
        i.productId === productId ? { ...i, quantityAvailable: next, lowStock: next <= i.minimumQuantity, updatedAt: nowIso() } : i,
      );
    }
    const mv: StockMovement = {
      id: uid(),
      productId,
      movementType: dir === "in" ? "IN" : "OUT",
      quantity: qty,
      previousQuantity: prev,
      newQuantity: next,
      movementDate: nowIso(),
      reason: (data.reason as string | null) ?? null,
      referenceId: null,
    };
    movements = [mv, ...movements];
    return mv as T;
  }
  match = p.match(/^\/api\/v1\/stock\/(\d+)$/);
  if (match && m === "PUT") {
    const productId = Number(match[1]);
    const next = Number(data.quantity ?? data.newQuantity ?? 0);
    inventory = inventory.map((i) =>
      i.productId === productId ? { ...i, quantityAvailable: next, lowStock: next <= i.minimumQuantity, updatedAt: nowIso() } : i,
    );
    return undefined as T;
  }

  // Marketing
  if (p === "/api/v1/performance/overview") return buildOverview() as T;
  if (p === "/api/v1/social-accounts") {
    if (m === "POST") {
      const created: SocialAccount = {
        id: uid(),
        storeId: 1,
        ownerEmail: profile.email,
        platform: String(data.platform ?? "INSTAGRAM") as SocialAccount["platform"],
        accountName: String(data.accountName ?? "Compte"),
        accountHandle: (data.accountHandle as string | null) ?? null,
        connected: true,
        connectedAt: nowIso(),
        disconnectedAt: null,
      };
      socialAccounts = [created, ...socialAccounts];
      return created as T;
    }
    return socialAccounts as T;
  }
  match = p.match(/^\/api\/v1\/social-accounts\/(\d+)\/(connect|disconnect)$/);
  if (match) {
    const id = Number(match[1]);
    const connected = match[2] === "connect";
    socialAccounts = socialAccounts.map((a) =>
      a.id === id ? { ...a, connected, connectedAt: connected ? nowIso() : a.connectedAt, disconnectedAt: connected ? null : nowIso() } : a,
    );
    return socialAccounts.find((a) => a.id === id) as T;
  }
  match = p.match(/^\/api\/v1\/social-accounts\/(\d+)$/);
  if (match && m === "DELETE") {
    const id = Number(match[1]);
    socialAccounts = socialAccounts.filter((a) => a.id !== id);
    return undefined as T;
  }
  if (p === "/api/v1/campaigns") {
    if (m === "POST") {
      const id = uid();
      const created: Campaign = {
        id,
        campaignId: id,
        storeId: 1,
        ownerEmail: profile.email,
        name: String(data.name ?? "Nouvelle campagne"),
        channel: (data.channel as string | null) ?? null,
        objective: (data.objective as string | null) ?? null,
        budget: data.budget ? Number(data.budget) : null,
        startDate: (data.startDate as string | null) ?? null,
        endDate: (data.endDate as string | null) ?? null,
        status: "DRAFT",
        contentsCount: 0,
        publicationsCount: 0,
        createdAt: nowIso(),
        updatedAt: nowIso(),
      };
      campaigns = [created, ...campaigns];
      return created as T;
    }
    return springPage(campaigns) as T;
  }
  match = p.match(/^\/api\/v1\/campaigns\/(\d+)\/performance$/);
  if (match) {
    const id = Number(match[1]);
    const c = campaigns.find((item) => item.id === id) ?? campaigns[0];
    const perf: CampaignPerformance = {
      campaignId: c.id,
      campaignName: c.name,
      status: c.status,
      totalPublications: 2,
      publishedCount: 1,
      scheduledCount: 1,
      cancelledCount: 0,
      totalReach: 48200,
      totalLikes: 3330,
      totalComments: 238,
      totalShares: 490,
      overallEngagementRate: 8.42,
      platformBreakdown: buildOverview().platformBreakdown,
    };
    return perf as T;
  }
  match = p.match(/^\/api\/v1\/campaigns\/(\d+)\/contents$/);
  if (match) {
    const campaignId = Number(match[1]);
    if (m === "POST") {
      const created: MarketingContent = {
        id: uid(),
        campaignId,
        campaignName: campaigns.find((c) => c.id === campaignId)?.name ?? "",
        title: String(data.title ?? "Contenu"),
        description: (data.description as string | null) ?? null,
        mediaUrl: (data.mediaUrl as string | null) ?? null,
        contentType: (data.contentType as MarketingContent["contentType"]) ?? "POST",
        createdAt: nowIso(),
        updatedAt: nowIso(),
      };
      contents = [created, ...contents];
      return created as T;
    }
    return contents.filter((item) => item.campaignId === campaignId) as T;
  }
  match = p.match(/^\/api\/v1\/campaigns\/(\d+)\/posts$/);
  if (match) {
    const campaignId = Number(match[1]);
    if (m === "POST") {
      const id = uid();
      const created: Publication = {
        id,
        postId: id,
        campaignId,
        storeId: 1,
        campaignName: campaigns.find((c) => c.id === campaignId)?.name ?? "",
        contentId: Number(data.contentId ?? 1),
        contentTitle: contents.find((ct) => ct.id === Number(data.contentId))?.title ?? "Contenu",
        contentDescription: null,
        mediaUrl: null,
        contentType: "POST",
        socialAccountId: Number(data.socialAccountId ?? 1),
        platform: "INSTAGRAM",
        accountName: "Medina Atelier",
        scheduledDate: (data.scheduledDate as string | null) ?? null,
        publishedAt: null,
        status: "SCHEDULED",
        caption: (data.caption as string | null) ?? null,
        lastAttemptAt: null,
        attemptCount: 0,
        failureReason: null,
        externalPostId: null,
        latestMetrics: null,
        createdAt: nowIso(),
        updatedAt: nowIso(),
      };
      publications = [created, ...publications];
      return created as T;
    }
    return publications.filter((item) => item.campaignId === campaignId) as T;
  }
  match = p.match(/^\/api\/v1\/campaigns\/(\d+)\/status$/);
  if (match) {
    const id = Number(match[1]);
    campaigns = campaigns.map((c) =>
      c.id === id ? { ...c, status: String(data.status ?? c.status) as Campaign["status"], updatedAt: nowIso() } : c,
    );
    return campaigns.find((c) => c.id === id) as T;
  }
  match = p.match(/^\/api\/v1\/campaigns\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      campaigns = campaigns.filter((c) => c.id !== id);
      return undefined as T;
    }
    if (m === "PUT") {
      campaigns = campaigns.map((c) => (c.id === id ? { ...c, ...data, updatedAt: nowIso() } : c));
    }
    return campaigns.find((c) => c.id === id) as T;
  }
  match = p.match(/^\/api\/v1\/contents\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      contents = contents.filter((c) => c.id !== id);
      return undefined as T;
    }
    contents = contents.map((c) => (c.id === id ? { ...c, ...data, updatedAt: nowIso() } : c));
    return contents.find((c) => c.id === id) as T;
  }
  if (p === "/api/v1/publications") {
    if (m === "POST") {
      const id = uid();
      const created: Publication = {
        id,
        postId: id,
        campaignId: Number(data.campaignId ?? 1),
        storeId: 1,
        campaignName: campaigns.find((c) => c.id === Number(data.campaignId ?? 1))?.name ?? "",
        contentId: Number(data.contentId ?? 1),
        contentTitle: contents.find((ct) => ct.id === Number(data.contentId))?.title ?? "Publication",
        contentDescription: null,
        mediaUrl: null,
        contentType: "POST",
        socialAccountId: Number(data.socialAccountId ?? 1),
        platform: "INSTAGRAM",
        accountName: "Medina Atelier",
        scheduledDate: (data.scheduledDate as string | null) ?? null,
        publishedAt: null,
        status: "SCHEDULED",
        caption: (data.caption as string | null) ?? null,
        lastAttemptAt: null,
        attemptCount: 0,
        failureReason: null,
        externalPostId: null,
        latestMetrics: null,
        createdAt: nowIso(),
        updatedAt: nowIso(),
      };
      publications = [created, ...publications];
      return created as T;
    }
    return paged(publications) as T;
  }
  match = p.match(/^\/api\/v1\/publications\/(\d+)\/(publish|cancel)$/);
  if (match) {
    const id = Number(match[1]);
    const status = match[2] === "publish" ? "PUBLISHED" : "CANCELLED";
    publications = publications.map((pub) =>
      pub.id === id ? { ...pub, status, publishedAt: status === "PUBLISHED" ? nowIso() : pub.publishedAt, updatedAt: nowIso() } : pub,
    );
    return publications.find((pub) => pub.id === id) as T;
  }
  match = p.match(/^\/api\/v1\/publications\/(\d+)\/metrics$/);
  if (match) {
    const pubId = Number(match[1]);
    if (m === "POST") {
      const created: PerformanceMetric = {
        id: uid(),
        publicationId: pubId,
        platform: "INSTAGRAM",
        reach: Number(data.reach ?? 0),
        likes: Number(data.likes ?? 0),
        comments: Number(data.comments ?? 0),
        shares: Number(data.shares ?? 0),
        engagementRate: 6.4,
        dataSource: "DEMO",
        recordedAt: nowIso(),
        updatedAt: nowIso(),
      };
      metricsList = [created, ...metricsList];
      return created as T;
    }
    return metricsList.filter((mt) => mt.publicationId === pubId) as T;
  }
  match = p.match(/^\/api\/v1\/publications\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      publications = publications.filter((pub) => pub.id !== id);
      return undefined as T;
    }
    publications = publications.map((pub) => (pub.id === id ? { ...pub, ...data, updatedAt: nowIso() } : pub));
    return publications.find((pub) => pub.id === id) as T;
  }

  // Startup Builder
  if (p === "/api/projects") {
    if (m === "POST") {
      const created: StartupProject = {
        id: uid(),
        ownerId: 1,
        name: String(data.name ?? "Nouveau projet"),
        description: (data.description as string | null) ?? null,
        category: (data.category as string | null) ?? null,
        status: String(data.status ?? "PLANNING"),
        createdAt: nowIso(),
      };
      projects = [created, ...projects];
      return created as T;
    }
    return projects as T;
  }
  match = p.match(/^\/api\/projects\/(\d+)\/ideas$/);
  if (match) {
    const projectId = Number(match[1]);
    if (m === "POST") {
      const created: BusinessIdea = {
        id: uid(),
        projectId,
        title: String(data.title ?? "Idée"),
        description: (data.description as string | null) ?? null,
        targetMarket: (data.targetMarket as string | null) ?? null,
        problemSolved: (data.problemSolved as string | null) ?? null,
      };
      ideas = [created, ...ideas];
      return created as T;
    }
    return ideas.filter((i) => i.projectId === projectId) as T;
  }
  match = p.match(/^\/api\/projects\/(\d+)\/plan$/);
  if (match) {
    const projectId = Number(match[1]);
    if (m === "DELETE") {
      delete plans[projectId];
      return undefined as T;
    }
    if (m === "POST" || m === "PUT") {
      plans[projectId] = {
        id: plans[projectId]?.id ?? uid(),
        projectId,
        objectives: String(data.objectives ?? ""),
        targetAudience: (data.targetAudience as string | null) ?? null,
        revenueModel: (data.revenueModel as string | null) ?? null,
        estimatedBudget: data.estimatedBudget !== null && data.estimatedBudget !== undefined ? Number(data.estimatedBudget) : null,
      };
      return plans[projectId] as T;
    }
    return (plans[projectId] ?? null) as T;
  }
  match = p.match(/^\/api\/projects\/(\d+)\/goals$/);
  if (match) {
    const projectId = Number(match[1]);
    if (m === "POST") {
      const created: ProjectGoal = {
        id: uid(),
        projectId,
        title: String(data.title ?? "Objectif"),
        description: (data.description as string | null) ?? null,
        deadline: (data.deadline as string | null) ?? null,
        status: String(data.status ?? "TODO"),
      };
      goals = [created, ...goals];
      return created as T;
    }
    return goals.filter((g) => g.projectId === projectId) as T;
  }
  match = p.match(/^\/api\/projects\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      projects = projects.filter((pr) => pr.id !== id);
      return undefined as T;
    }
    if (m === "PUT") {
      projects = projects.map((pr) => (pr.id === id ? { ...pr, ...data, id } : pr));
    }
    return projects.find((pr) => pr.id === id) as T;
  }
  match = p.match(/^\/api\/ideas\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      ideas = ideas.filter((i) => i.id !== id);
      return undefined as T;
    }
    ideas = ideas.map((i) => (i.id === id ? { ...i, ...data, id } : i));
    return ideas.find((i) => i.id === id) as T;
  }
  match = p.match(/^\/api\/goals\/(\d+)\/tasks$/);
  if (match) {
    const goalId = Number(match[1]);
    if (m === "POST") {
      const created: ProjectTask = {
        id: uid(),
        goalId,
        title: String(data.title ?? "Tâche"),
        description: (data.description as string | null) ?? null,
        dueDate: (data.dueDate as string | null) ?? null,
        status: String(data.status ?? "TODO"),
      };
      tasks = [created, ...tasks];
      return created as T;
    }
    return tasks.filter((t) => t.goalId === goalId) as T;
  }
  match = p.match(/^\/api\/goals\/(\d+)\/complete$/);
  if (match) {
    const id = Number(match[1]);
    goals = goals.map((g) => (g.id === id ? { ...g, status: "COMPLETED" } : g));
    return goals.find((g) => g.id === id) as T;
  }
  match = p.match(/^\/api\/goals\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      goals = goals.filter((g) => g.id !== id);
      tasks = tasks.filter((t) => t.goalId !== id);
      return undefined as T;
    }
    goals = goals.map((g) => (g.id === id ? { ...g, ...data, id } : g));
    return goals.find((g) => g.id === id) as T;
  }
  match = p.match(/^\/api\/tasks\/(\d+)\/complete$/);
  if (match) {
    const id = Number(match[1]);
    tasks = tasks.map((t) => (t.id === id ? { ...t, status: "COMPLETED" } : t));
    return tasks.find((t) => t.id === id) as T;
  }
  match = p.match(/^\/api\/tasks\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      tasks = tasks.filter((t) => t.id !== id);
      return undefined as T;
    }
    tasks = tasks.map((t) => (t.id === id ? { ...t, ...data, id } : t));
    return tasks.find((t) => t.id === id) as T;
  }

  // Brand Studio
  if (p === "/api/brands/palettes/suggestions") return PALETTES as T;
  if (p === "/api/brands") {
    if (m === "POST") {
      const created: Brand = {
        id: uid(),
        projectId: data.projectId ? Number(data.projectId) : null,
        name: String(data.name ?? "Nouvelle marque"),
        slogan: (data.slogan as string | null) ?? null,
        description: (data.description as string | null) ?? null,
        ownerEmail: profile.email,
        primaryColor: (data.primaryColor as string | null) ?? "#0F5E4D",
        secondaryColor: (data.secondaryColor as string | null) ?? "#1D3557",
        accentColor: (data.accentColor as string | null) ?? "#34D399",
        backgroundColor: (data.backgroundColor as string | null) ?? "#F4F7F6",
        fontHeading: (data.fontHeading as string | null) ?? "Schibsted Grotesk",
        fontBody: (data.fontBody as string | null) ?? "Golos Text",
        logoUrl: (data.logoUrl as string | null) ?? null,
        brandVoice: (data.brandVoice as string | null) ?? null,
        createdAt: nowIso(),
        updatedAt: nowIso(),
      };
      brands = [created, ...brands];
      return created as T;
    }
    return brands as T;
  }
  match = p.match(/^\/api\/brands\/(\d+)\/identity-kit$/);
  if (match) {
    const id = Number(match[1]);
    const b = brands.find((item) => item.id === id) ?? brands[0];
    const kit: BrandIdentityKit = {
      brandId: b.id,
      brandName: b.name,
      slogan: b.slogan,
      brandVoice: b.brandVoice,
      colorPalette: {
        primary: b.primaryColor ?? "#0F5E4D",
        secondary: b.secondaryColor ?? "#1D3557",
        accent: b.accentColor ?? "#34D399",
        background: b.backgroundColor ?? "#F4F7F6",
      },
      typography: {
        heading: b.fontHeading ?? "Schibsted Grotesk",
        body: b.fontBody ?? "Golos Text",
      },
      assets: brandAssets.filter((a) => a.brandId === b.id),
    };
    return kit as T;
  }
  match = p.match(/^\/api\/brands\/(\d+)\/assets$/);
  if (match) {
    const brandId = Number(match[1]);
    if (m === "POST") {
      const created: BrandAsset & { brandId: number } = {
        id: uid(),
        brandId,
        assetName: String(data.assetName ?? "Ressource"),
        assetType: String(data.assetType ?? "LOGO") as BrandAsset["assetType"],
        fileUrl: String(data.fileUrl ?? "https://marketlab.tn"),
        fileSize: data.fileSize ? Number(data.fileSize) : null,
        mimeType: (data.mimeType as string | null) ?? null,
        uploadedAt: nowIso(),
      };
      brandAssets = [created, ...brandAssets];
      return created as T;
    }
    return brandAssets.filter((a) => a.brandId === brandId) as T;
  }
  match = p.match(/^\/api\/brands\/assets\/(\d+)$/);
  if (match && m === "DELETE") {
    const id = Number(match[1]);
    brandAssets = brandAssets.filter((a) => a.id !== id);
    return undefined as T;
  }
  match = p.match(/^\/api\/brands\/(\d+)$/);
  if (match) {
    const id = Number(match[1]);
    if (m === "DELETE") {
      brands = brands.filter((b) => b.id !== id);
      return undefined as T;
    }
    if (m === "PUT") {
      brands = brands.map((b) => (b.id === id ? { ...b, ...data, id, updatedAt: nowIso() } : b));
    }
    return brands.find((b) => b.id === id) as T;
  }

  // AI Assistant
  if (p === "/api/ai/conversations") return conversations as T;
  match = p.match(/^\/api\/ai\/conversations\/(\d+)\/messages$/);
  if (match) return (messagesByConv[Number(match[1])] ?? []) as T;
  match = p.match(/^\/api\/ai\/conversations\/(\d+)$/);
  if (match && m === "DELETE") {
    const id = Number(match[1]);
    conversations = conversations.filter((c) => c.id !== id);
    delete messagesByConv[id];
    return undefined as T;
  }
  if (p === "/api/ai/chat" && m === "POST") {
    const convId = data.conversationId ? Number(data.conversationId) : uid();
    const userMsg: AiMessage = {
      id: uid(),
      sender: "USER",
      content: String(data.message ?? ""),
      promptType: (data.promptType as AiMessage["promptType"]) ?? "GENERAL_CHAT",
      createdAt: nowIso(),
    };
    const replyText = `Voici une piste directe pour « ${userMsg.content.slice(0, 60)} » : appuyez-vous sur votre finition Émeraude, gardez un message court et orientez vers la livraison rapide au Maghreb.`;
    const assistantMsg: AiMessage = {
      id: uid(),
      sender: "ASSISTANT",
      content: replyText,
      promptType: userMsg.promptType,
      createdAt: nowIso(),
    };
    if (!conversations.some((c) => c.id === convId)) {
      conversations = [{ id: convId, projectId: 1, userEmail: profile.email, title: userMsg.content.slice(0, 36) || "Nouvelle discussion", createdAt: nowIso(), updatedAt: nowIso() }, ...conversations];
    }
    messagesByConv[convId] = [...(messagesByConv[convId] ?? []), userMsg, assistantMsg];
    const res: AiChatResponse = {
      conversationId: convId,
      reply: replyText,
      promptType: userMsg.promptType,
      suggestedFollowUps: ["Décliner en 3 slogans", "Rédiger une fiche produit"],
    };
    return res as T;
  }
  if (p === "/api/ai/generate" && m === "POST") {
    const topic = String(data.topic ?? "votre marque");
    const res: AiGenerateResponse = {
      taskType: (data.taskType as AiGenerateResponse["taskType"]) ?? "GENERATE_SLOGANS",
      topic,
      suggestions: [
        `${topic} — Pensé pour durer, livré près de chez vous.`,
        `L'essentiel de ${topic}, sans compromis.`,
        `${topic} : la signature locale qui change tout.`,
      ],
      formattedOutput: `Trois propositions prêtes à publier pour ${topic}.`,
    };
    return res as T;
  }
  if (p === "/api/ai/recommendations") return recommendations as T;
  match = p.match(/^\/api\/ai\/recommendations\/(\d+)\/apply$/);
  if (match) {
    const id = Number(match[1]);
    recommendations = recommendations.map((r) => (r.id === id ? { ...r, applied: true } : r));
    return undefined as T;
  }

  return undefined as T;
}
