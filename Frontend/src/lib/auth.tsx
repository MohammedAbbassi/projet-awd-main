"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { useRouter } from "next/navigation";
import useSWR from "swr";
import { toast } from "sonner";
import {
  UNAUTHORIZED_EVENT,
  apiFetch,
  clearSession,
  fetcher,
  isExpired,
  readSession,
  writeSession,
} from "@/lib/api";
import type { AuthResponse, Session, UserProfile } from "@/lib/types";

interface LoginPayload {
  email: string;
  password: string;
}

interface RegisterPayload {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phone?: string;
  role?: string;
}

interface AuthContextValue {
  session: Session | null;
  profile: UserProfile | null;
  ready: boolean;
  profileLoading: boolean;
  login: (payload: LoginPayload) => Promise<void>;
  register: (payload: RegisterPayload) => Promise<void>;
  logout: () => void;
  refreshProfile: () => Promise<unknown>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function persist(response: AuthResponse): Session {
  const session: Session = {
    accessToken: response.accessToken,
    tokenType: response.tokenType || "Bearer",
    email: response.email,
    roles: response.roles ?? [],
    expiresAt: Date.now() + (response.expiresInMs || 3_600_000),
  };
  writeSession(session);
  return session;
}

/** Only same-origin relative paths are honoured after login. */
function nextTarget(): string {
  if (typeof window === "undefined") return "/app";
  const candidate = new URLSearchParams(window.location.search).get("next");
  if (candidate && candidate.startsWith("/") && !candidate.startsWith("//")) return candidate;
  return "/app";
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const router = useRouter();
  const [session, setSession] = useState<Session | null>(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    const stored = readSession();
    if (stored && isExpired(stored)) {
      clearSession();
      setSession(null);
    } else {
      setSession(stored);
    }
    setReady(true);
  }, []);

  const { data: profile, isLoading: profileLoading, mutate } = useSWR<UserProfile>(
    session ? "/api/v1/users/me" : null,
    fetcher,
    { revalidateOnFocus: false, shouldRetryOnError: false },
  );

  const logout = useCallback(() => {
    clearSession();
    setSession(null);
    router.replace("/login");
  }, [router]);

  useEffect(() => {
    function onUnauthorized() {
      if (!readSession()) return;
      clearSession();
      setSession(null);
      toast.error("Session expirée", { description: "Reconnectez-vous pour continuer." });
      const next = window.location.pathname + window.location.search;
      router.replace(`/login?expired=1&next=${encodeURIComponent(next)}`);
    }
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
  }, [router]);

  const login = useCallback(
    async (payload: LoginPayload) => {
      const response = await apiFetch<AuthResponse>("/api/v1/auth/login", {
        method: "POST",
        body: payload,
        auth: false,
      });
      const stored = persist(response);
      setSession(stored);
      router.replace(nextTarget());
      router.refresh();
    },
    [router],
  );

  const register = useCallback(
    async (payload: RegisterPayload) => {
      const response = await apiFetch<AuthResponse>("/api/v1/auth/register", {
        method: "POST",
        body: payload,
        auth: false,
      });
      const stored = persist(response);
      setSession(stored);
      router.replace("/app");
      router.refresh();
    },
    [router],
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      session,
      profile: profile ?? null,
      ready,
      profileLoading,
      login,
      register,
      logout,
      refreshProfile: () => mutate(),
    }),
    [session, profile, ready, profileLoading, login, register, logout, mutate],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth must be used inside AuthProvider");
  return context;
}

export function useSession(): Session | null {
  return useAuth().session;
}
