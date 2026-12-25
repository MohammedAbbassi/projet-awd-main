export type UserRole = 'ROLE_USER' | 'ROLE_SELLER' | 'ROLE_ADMIN';

export type AuthMode = 'none' | 'keycloak' | 'dev-jwt';

export interface KeycloakSettings {
  url: string;
  realm: string;
  clientId: string;
}

export interface AuthSession {
  authenticated: boolean;
  mode: AuthMode;
  token: string | null;
  email: string | null;
  username: string | null;
  roles: UserRole[];
  isAdmin: boolean;
  canUseMarketing: boolean;
  expiresAt: number | null;
  issuer: string | null;
}

export const EMPTY_AUTH_SESSION: AuthSession = {
  authenticated: false,
  mode: 'none',
  token: null,
  email: null,
  username: null,
  roles: [],
  isAdmin: false,
  canUseMarketing: false,
  expiresAt: null,
  issuer: null,
};
