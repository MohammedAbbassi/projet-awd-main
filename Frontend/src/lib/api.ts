import type { AuthResponse, Session } from "./types";
import {
  DEMO_TOKEN,
  buildFallbackRegisterAuth,
  fallbackDemoAuth,
  handleDemoRequest,
  isInstantDemoLogin,
} from "./demo-backend";

export const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8085";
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
  } catch {
    return null;
  }
}

export function writeSession(session: Session): void {
  window.localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

export function clearSession(): void {
  if (typeof window === "undefined") return;
  window.localStorage.removeItem(SESSION_KEY);
}

export function isExpired(session: Session | null): boolean {
  if (!session) return true;
  return Number.isFinite(session.expiresAt) && session.expiresAt <= Date.now();
}

type RequestOptions = Omit<RequestInit, "body"> & {
  body?: unknown;
  auth?: boolean;
  raw?: boolean;
};

function extractMessage(status: number, payload: unknown): string {
  if (payload && typeof payload === "object") {
    const record = payload as Record<string, unknown>;
    const candidates = [record.message, record.error, record.detail, record.title];
    for (const candidate of candidates) {
      if (typeof candidate === "string" && candidate.trim().length > 0) {
        return candidate;
      }
    }
    if (Array.isArray(record.errors) && record.errors.length > 0) {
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

/** Single entry point for every backend call. Everything goes through the gateway. */
export async function apiFetch<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { body, auth = true, raw = false, headers, ...rest } = options;
  const method = (rest.method ?? (body !== undefined ? "POST" : "GET")).toUpperCase();
  const finalHeaders = new Headers(headers);

  if (body !== undefined && !(body instanceof FormData)) {
    finalHeaders.set("Content-Type", "application/json");
  }
  finalHeaders.set("Accept", "application/json");

  const session = auth ? readSession() : null;
  if (session?.accessToken === DEMO_TOKEN) {
    return handleDemoRequest<T>(path, method, body);
  }
  if (session) {
    finalHeaders.set("Authorization", `Bearer ${session.accessToken}`);
  }

  if (path === "/api/v1/auth/login" && method === "POST" && body && typeof body === "object") {
    const creds = body as { email?: string; password?: string };
    const instant = isInstantDemoLogin(creds.email ?? "", creds.password ?? "");
    if (instant) return instant as T;
  }

  let response: Response;
  try {
    response = await fetch(`${API_URL}${path.startsWith("/") ? path : `/${path}`}`, {
      ...rest,
      method,
      headers: finalHeaders,
      body:
        body === undefined
          ? undefined
          : body instanceof FormData
            ? body
            : JSON.stringify(body),
    });
  } catch {
    if (path === "/api/v1/auth/login" && method === "POST" && body && typeof body === "object") {
      const creds = body as { email?: string; password?: string };
      const demoFallback = fallbackDemoAuth(creds.email ?? "", creds.password ?? "");
      if (demoFallback) return demoFallback as T;
    }
    if (path === "/api/v1/auth/register" && method === "POST" && body && typeof body === "object") {
      return buildFallbackRegisterAuth(body as Record<string, unknown>) as T;
    }
    throw new ApiError(
      "Impossible de joindre le serveur. Utilisez le compte de démonstration (demo@marketlab.tn / demo1234).",
      0,
      path,
    );
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  let payload: unknown = null;
  if (text) {
    try {
      payload = JSON.parse(text);
    } catch {
      payload = text;
    }
  }

  if (!response.ok) {
    if (response.status === 401 && auth && typeof window !== "undefined") {
      window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
    }
    throw new ApiError(extractMessage(response.status, payload), response.status, path);
  }

  if (raw) return payload as T;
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

/** SWR fetcher keyed by path. */
export const fetcher = <T,>(path: string): Promise<T> => apiFetch<T>(path);

export function messageFrom(error: unknown): string {
  if (error instanceof ApiError) return error.message;
  if (error instanceof Error) return error.message;
  return "Une erreur inattendue est survenue.";
}
