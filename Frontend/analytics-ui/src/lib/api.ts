import type { Session } from "./types";
import {
  DEMO_TOKEN,
  buildFallbackRegisterAuth,
  fallbackDemoAuth,
  handleDemoRequest,
  isInstantDemoLogin,
} from "./demo-backend";

export const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
export const SESSION_KEY = "tijara.session";
export const UNAUTHORIZED_EVENT = "tijara:unauthorized";

export class ApiError extends Error {
  status: number;
  path: string;
  constructor(message: string, status: number, path: string) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.path = path;
  }
}

export function readSession(): Session | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(SESSION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Session;
    if (!parsed.accessToken || !parsed.email) return null;
    return parsed;
  } catch { return null; }
}
export function writeSession(session: Session): void {
  window.localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}
export function clearSession(): void {
  if (typeof window !== "undefined") window.localStorage.removeItem(SESSION_KEY);
}
export function isExpired(session: Session | null): boolean {
  return !session || (Number.isFinite(session.expiresAt) && session.expiresAt <= Date.now());
}

type RequestOptions = Omit<RequestInit, "body"> & { body?: unknown; auth?: boolean; raw?: boolean };

function extractMessage(status: number, payload: unknown): string {
  if (payload && typeof payload === "object") {
    const record = payload as Record<string, unknown>;
    for (const value of [record.message, record.error, record.detail, record.title]) {
      if (typeof value === "string" && value.trim()) return value;
    }
    if (Array.isArray(record.errors) && record.errors.length) {
      const first = record.errors[0] as Record<string, unknown>;
      if (typeof first?.defaultMessage === "string") return first.defaultMessage;
    }
  }
  if (status === 401) return "Session expirée ou identifiants invalides.";
  if (status === 403) return "Accès refusé pour ce rôle.";
  if (status === 404) return "Ressource introuvable.";
  if (status === 409) return "Conflit : l'action n'est pas permise dans cet état.";
  if (status >= 500) return "Le service est momentanément indisponible.";
  return `Requête refusée (HTTP ${status}).`;
}

// Only these routes exist in the currently configured local Startup Builder gateway.
function isStartupBuilderPath(path: string): boolean {
  return /^\/api\/(projects|ideas|goals|tasks)(\/|$)/.test(path);
}
function isAnalyticsServicePath(path: string): boolean {
  return /^\/(analytics|reports|dashboards|metrics)(\/|$)/.test(path);
}

function gatewayPath(path: string): string {
  // Startup Builder is exposed by the integrated Gateway at /api/**.
  // Analytics uses its native /analytics, /reports, /dashboards and /metrics paths.
  return path.startsWith("/") ? path : `/${path}`;
}

/** Single entry point for backend calls. The browser talks only to API Gateway. */
export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { body, auth = true, raw = false, headers, ...rest } = options;
  const method = (rest.method ?? (body !== undefined ? "POST" : "GET")).toUpperCase();
  const finalHeaders = new Headers(headers);
  if (body !== undefined && typeof FormData !== "undefined" && !(body instanceof FormData)) {
    finalHeaders.set("Content-Type", "application/json");
  }
  finalHeaders.set("Accept", "application/json");

  const session = auth ? readSession() : null;
  const startupBuilderRequest = isStartupBuilderPath(path);
  const analyticsServiceRequest = isAnalyticsServicePath(path);
  // Keep demo data only for modules whose backends are not yet connected locally.
  // Never fake Startup Builder or Analytics: both must reach their real services through Gateway.
  if (session?.accessToken === DEMO_TOKEN && !startupBuilderRequest && !analyticsServiceRequest) {
    return handleDemoRequest<T>(path, method, body);
  }
  if (session?.accessToken === DEMO_TOKEN && (startupBuilderRequest || analyticsServiceRequest)) {
    const service = analyticsServiceRequest ? "Analytics" : "Startup Builder";
    throw new ApiError(`${service} requires a real JWT session issued by the Identity service. The demo account cannot access live backend data.`, 401, path);
  }
  if (session && session.accessToken !== DEMO_TOKEN) {
    finalHeaders.set("Authorization", `Bearer ${session.accessToken}`);
  }

  if (path === "/api/v1/auth/login" && method === "POST" && body && typeof body === "object") {
    const credentials = body as { email?: string; password?: string };
    const instant = isInstantDemoLogin(credentials.email ?? "", credentials.password ?? "");
    if (instant) return instant as T;
  }

  let response: Response;
  try {
    response = await fetch(`${API_URL}${gatewayPath(path)}`, {
      ...rest,
      method,
      headers: finalHeaders,
      body: body === undefined ? undefined :
        typeof FormData !== "undefined" && body instanceof FormData ? body : JSON.stringify(body),
    });
  } catch {
    if (!startupBuilderRequest && path === "/api/v1/auth/login" && method === "POST" && body && typeof body === "object") {
      const credentials = body as { email?: string; password?: string };
      const fallback = fallbackDemoAuth(credentials.email ?? "", credentials.password ?? "");
      if (fallback) return fallback as T;
    }
    if (!startupBuilderRequest && path === "/api/v1/auth/register" && method === "POST" && body && typeof body === "object") {
      return buildFallbackRegisterAuth(body as Record<string, unknown>) as T;
    }
    throw new ApiError("Impossible de joindre l'API Gateway. Vérifiez que Eureka, le service concerné et le Gateway sont démarrés.", 0, path);
  }

  if (response.status === 204) return undefined as T;
  const responseText = await response.text();
  let payload: unknown = null;
  if (responseText) {
    try { payload = JSON.parse(responseText); } catch { payload = responseText; }
  }
  if (!response.ok) {
    if (response.status === 401 && auth && typeof window !== "undefined") {
      window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
    }
    throw new ApiError(extractMessage(response.status, payload), response.status, path);
  }
  return payload as T;
}

export function qs(params: Record<string, string | number | boolean | null | undefined>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined || value === null || value === "") continue;
    search.set(key, String(value));
  }
  const serialized = search.toString();
  return serialized ? `?${serialized}` : "";
}
export const fetcher = <T,>(path: string): Promise<T> => apiFetch<T>(path);
export function messageFrom(error: unknown): string {
  if (error instanceof ApiError) return error.message;
  if (error instanceof Error) return error.message;
  return "Une erreur inattendue est survenue.";
}
