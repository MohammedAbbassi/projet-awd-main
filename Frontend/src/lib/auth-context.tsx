'use client';

import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import Keycloak from 'keycloak-js';
import type { AuthSession, KeycloakSettings, UserRole } from '@/types/auth';
import { EMPTY_AUTH_SESSION } from '@/types/auth';
import { APP_ENV } from './env';
import { configureHttpClient } from './http-client';
import { decodeJwtClaims, isJwtExpired, signLocalHs256Jwt } from './jwt';
import { useToast } from './toast-context';

const SESSION_TOKEN_KEY = 'tijara360.auth.token';
const SESSION_MODE_KEY = 'tijara360.auth.mode';
const KEYCLOAK_CFG_KEY = 'tijara360.keycloak.cfg';

interface AuthContextValue {
  session: AuthSession;
  initialized: boolean;
  isAuthenticated: boolean;
  isAdmin: boolean;
  canUseMarketing: boolean;
  keycloakSettings: KeycloakSettings;
  lastAuthError: string | null;
  updateKeycloakSettings: (next: KeycloakSettings) => void;
  loginWithKeycloak: (customSettings?: KeycloakSettings) => Promise<void>;
  loginWithBearerToken: (rawToken: string) => void;
  loginWithLocalHmac: (email: string, roles: UserRole[], hmacSecret: string) => Promise<void>;
  logout: () => Promise<void>;
  hasAnyRole: (allowed: readonly UserRole[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function loadStoredKeycloakSettings(): KeycloakSettings {
  if (typeof window === 'undefined') {
    return { ...APP_ENV.keycloak };
  }
  try {
    const raw = localStorage.getItem(KEYCLOAK_CFG_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<KeycloakSettings>;
      if (parsed.url && parsed.realm && parsed.clientId) {
        return { url: parsed.url, realm: parsed.realm, clientId: parsed.clientId };
      }
    }
  } catch {
    // ignore storage errors
  }
  return { ...APP_ENV.keycloak };
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const toast = useToast();
  const keycloakRef = useRef<Keycloak | null>(null);
  const initStartedRef = useRef(false);

  const [keycloakSettings, setKeycloakSettings] = useState<KeycloakSettings>(() =>
    loadStoredKeycloakSettings()
  );
  const [session, setSession] = useState<AuthSession>(EMPTY_AUTH_SESSION);
  const [initialized, setInitialized] = useState(false);
  const [lastAuthError, setLastAuthError] = useState<string | null>(null);
  const sessionRef = useRef<AuthSession>(EMPTY_AUTH_SESSION);

  useEffect(() => {
    sessionRef.current = session;
  }, [session]);

  const clearStorage = useCallback(() => {
    try {
      sessionStorage.removeItem(SESSION_TOKEN_KEY);
      sessionStorage.removeItem(SESSION_MODE_KEY);
    } catch {
      // ignore
    }
  }, []);

  const clearSessionOnly = useCallback(() => {
    sessionRef.current = EMPTY_AUTH_SESSION;
    setSession(EMPTY_AUTH_SESSION);
    clearStorage();
  }, [clearStorage]);

  const applyBearerToken = useCallback(
    (token: string, mode: 'keycloak' | 'dev-jwt', persistToken: boolean, clientId: string) => {
      const claims = decodeJwtClaims(token, clientId);
      if (isJwtExpired(claims.expiresAt)) {
        throw new Error('Ce jeton JWT est expire.');
      }
      if (claims.roles.length === 0) {
        throw new Error('Aucun role autorise (ROLE_USER, ROLE_SELLER ou ROLE_ADMIN) trouve dans ce jeton.');
      }

      const next: AuthSession = {
        authenticated: true,
        mode,
        token,
        email: claims.email,
        username: claims.username,
        roles: claims.roles,
        isAdmin: claims.roles.includes('ROLE_ADMIN'),
        canUseMarketing: claims.roles.some(
          (r) => r === 'ROLE_USER' || r === 'ROLE_SELLER' || r === 'ROLE_ADMIN'
        ),
        expiresAt: claims.expiresAt,
        issuer: claims.issuer,
      };

      sessionRef.current = next;
      setSession(next);
      try {
        sessionStorage.setItem(SESSION_MODE_KEY, mode);
        if (persistToken) {
          sessionStorage.setItem(SESSION_TOKEN_KEY, token);
        }
      } catch {
        // ignore storage failures
      }
    },
    []
  );

  useEffect(() => {
    if (initStartedRef.current) return;
    initStartedRef.current = true;

    const boot = async () => {
      const cfg = loadStoredKeycloakSettings();
      setKeycloakSettings(cfg);
      try {
        const savedMode = sessionStorage.getItem(SESSION_MODE_KEY);
        const savedToken = sessionStorage.getItem(SESSION_TOKEN_KEY);

        if (savedMode === 'dev-jwt' && savedToken) {
          try {
            applyBearerToken(savedToken, 'dev-jwt', false, cfg.clientId);
            setInitialized(true);
            return;
          } catch {
            clearStorage();
          }
        }

        const hasOidcCallback = /[?&#](code|state|session_state|error)=/.test(window.location.href);
        if (savedMode === 'keycloak' || hasOidcCallback) {
          const kc = new Keycloak({ url: cfg.url, realm: cfg.realm, clientId: cfg.clientId });
          keycloakRef.current = kc;
          try {
            const authenticated = await Promise.race([
              kc.init({
                onLoad: 'check-sso',
                pkceMethod: 'S256',
                checkLoginIframe: false,
              }),
              new Promise<boolean>((_, reject) =>
                setTimeout(() => reject(new Error('Keycloak SSO init timeout (3s)')), 3000)
              ),
            ]);
            if (authenticated && kc.token) {
              applyBearerToken(kc.token, 'keycloak', false, cfg.clientId);
            } else {
              clearStorage();
            }
          } catch {
            clearStorage();
          }
        }
      } finally {
        setInitialized(true);
      }
    };

    void boot();
  }, [applyBearerToken, clearStorage]);

  const ensureValidToken = useCallback(async (): Promise<string | null> => {
    const current = sessionRef.current;
    if (!current.authenticated || !current.token) {
      return null;
    }

    if (current.mode === 'keycloak' && keycloakRef.current) {
      try {
        await keycloakRef.current.updateToken(30);
        if (keycloakRef.current.token && keycloakRef.current.token !== current.token) {
          applyBearerToken(
            keycloakRef.current.token,
            'keycloak',
            false,
            keycloakSettings.clientId
          );
        }
      } catch {
        clearSessionOnly();
        return null;
      }
    }

    const updated = sessionRef.current;
    if (isJwtExpired(updated.expiresAt)) {
      clearSessionOnly();
      return null;
    }
    return updated.token;
  }, [applyBearerToken, clearSessionOnly, keycloakSettings.clientId]);

  useEffect(() => {
    configureHttpClient({
      getValidToken: ensureValidToken,
      onUnauthorized: () => {
        if (sessionRef.current.authenticated) {
          clearSessionOnly();
          toast.warning('Session expiree ou refusee', 'Veuillez vous reconnecter.');
          router.replace('/login');
        }
      },
      onForbidden: (apiErr) => {
        toast.error(apiErr.title, apiErr.message);
      },
    });
  }, [clearSessionOnly, ensureValidToken, router, toast]);

  const updateKeycloakSettings = useCallback((next: KeycloakSettings) => {
    const clean: KeycloakSettings = {
      url: next.url.trim().replace(/\/+$/, ''),
      realm: next.realm.trim(),
      clientId: next.clientId.trim(),
    };
    setKeycloakSettings(clean);
    keycloakRef.current = null;
    try {
      localStorage.setItem(KEYCLOAK_CFG_KEY, JSON.stringify(clean));
    } catch {
      // ignore
    }
  }, []);

  const loginWithKeycloak = useCallback(
    async (customSettings?: KeycloakSettings) => {
      setLastAuthError(null);
      const activeCfg = customSettings
        ? {
            url: customSettings.url.trim().replace(/\/+$/, ''),
            realm: customSettings.realm.trim(),
            clientId: customSettings.clientId.trim(),
          }
        : keycloakSettings;

      if (customSettings) {
        updateKeycloakSettings(activeCfg);
      }
      if (!activeCfg.url || !activeCfg.realm || !activeCfg.clientId) {
        const msg = 'Renseignez URL Keycloak, Realm et Client ID avant de lancer SSO.';
        setLastAuthError(msg);
        throw new Error(msg);
      }

      try {
        sessionStorage.setItem(SESSION_MODE_KEY, 'keycloak');
      } catch {
        // ignore
      }

      const kc = new Keycloak({
        url: activeCfg.url,
        realm: activeCfg.realm,
        clientId: activeCfg.clientId,
      });
      keycloakRef.current = kc;
      try {
        const authenticated = await kc.init({
          onLoad: 'login-required',
          pkceMethod: 'S256',
          checkLoginIframe: false,
          redirectUri: `${window.location.origin}/dashboard`,
        });
        if (authenticated && kc.token) {
          applyBearerToken(kc.token, 'keycloak', false, activeCfg.clientId);
          router.replace('/dashboard');
        }
      } catch (err) {
        clearStorage();
        const detail =
          err instanceof Error && err.message
            ? err.message
            : `Serveur Keycloak injoignable a ${activeCfg.url}/realms/${activeCfg.realm}`;
        setLastAuthError(detail);
        throw new Error(detail);
      }
    },
    [applyBearerToken, clearStorage, keycloakSettings, router, updateKeycloakSettings]
  );

  const loginWithBearerToken = useCallback(
    (rawToken: string) => {
      setLastAuthError(null);
      const cleaned = rawToken.replace(/^Bearer\s+/i, '').trim();
      applyBearerToken(cleaned, 'dev-jwt', true, keycloakSettings.clientId);
    },
    [applyBearerToken, keycloakSettings.clientId]
  );

  const loginWithLocalHmac = useCallback(
    async (email: string, roles: UserRole[], hmacSecret: string) => {
      setLastAuthError(null);
      const token = await signLocalHs256Jwt(email, roles, hmacSecret);
      applyBearerToken(token, 'dev-jwt', true, keycloakSettings.clientId);
    },
    [applyBearerToken, keycloakSettings.clientId]
  );

  const logout = useCallback(async () => {
    const mode = sessionRef.current.mode;
    const kc = keycloakRef.current;
    clearSessionOnly();
    setLastAuthError(null);

    if (mode === 'keycloak' && kc?.authenticated) {
      try {
        await kc.logout({ redirectUri: `${window.location.origin}/login` });
        return;
      } catch {
        // fallback to client redirect
      }
    }
    router.replace('/login');
  }, [clearSessionOnly, router]);

  const isAuthenticated =
    session.authenticated && Boolean(session.token) && !isJwtExpired(session.expiresAt);
  const isAdmin = isAuthenticated && session.isAdmin;
  const canUseMarketing = isAuthenticated && session.canUseMarketing;

  const hasAnyRole = useCallback(
    (allowed: readonly UserRole[]) =>
      isAuthenticated && allowed.some((r) => session.roles.includes(r)),
    [isAuthenticated, session.roles]
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      session,
      initialized,
      isAuthenticated,
      isAdmin,
      canUseMarketing,
      keycloakSettings,
      lastAuthError,
      updateKeycloakSettings,
      loginWithKeycloak,
      loginWithBearerToken,
      loginWithLocalHmac,
      logout,
      hasAnyRole,
    }),
    [
      session,
      initialized,
      isAuthenticated,
      isAdmin,
      canUseMarketing,
      keycloakSettings,
      lastAuthError,
      updateKeycloakSettings,
      loginWithKeycloak,
      loginWithBearerToken,
      loginWithLocalHmac,
      logout,
      hasAnyRole,
    ]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth doit etre utilise a l interieur de AuthProvider');
  }
  return ctx;
}
