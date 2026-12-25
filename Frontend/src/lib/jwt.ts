import type { UserRole } from '@/types/auth';

export interface DecodedJwtClaims {
  email: string | null;
  username: string | null;
  roles: UserRole[];
  expiresAt: number | null;
  issuer: string | null;
  rawClaims: Record<string, unknown>;
}

const VALID_ROLES = new Set<UserRole>(['ROLE_USER', 'ROLE_SELLER', 'ROLE_ADMIN']);

export function base64UrlEncodeBytes(bytes: Uint8Array): string {
  let binary = '';
  for (const byte of bytes) {
    binary += String.fromCharCode(byte);
  }
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/g, '');
}

export function base64UrlEncodeText(text: string): string {
  return base64UrlEncodeBytes(new TextEncoder().encode(text));
}

export function base64UrlDecodeText(segment: string): string {
  const padded = segment.replace(/-/g, '+').replace(/_/g, '/') + '==='.slice((segment.length + 3) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return new TextDecoder().decode(bytes);
}

export function decodeJwtClaims(token: string, clientId?: string): DecodedJwtClaims {
  const parts = token.trim().split('.');
  if (parts.length !== 3 || !parts[1]) {
    throw new Error('Format JWT invalide (3 segments attendus).');
  }
  let payload: Record<string, unknown>;
  try {
    payload = JSON.parse(base64UrlDecodeText(parts[1])) as Record<string, unknown>;
  } catch {
    throw new Error('Impossible de decoder le payload JSON du jeton JWT.');
  }

  const emailVerified = payload.email_verified;
  const rawEmail = typeof payload.email === 'string' ? payload.email.trim() : '';
  const preferredUsername =
    typeof payload.preferred_username === 'string' ? payload.preferred_username.trim() : '';
  const subject = typeof payload.sub === 'string' ? payload.sub.trim() : '';

  const email =
    emailVerified !== false && rawEmail
      ? rawEmail
      : preferredUsername || subject || null;

  const username = preferredUsername || email || subject || null;
  const roles = extractNormalizedRoles(payload, clientId);

  const exp = typeof payload.exp === 'number' ? payload.exp * 1000 : null;
  const issuer = typeof payload.iss === 'string' ? payload.iss : null;

  return {
    email,
    username,
    roles,
    expiresAt: exp,
    issuer,
    rawClaims: payload,
  };
}

export function isJwtExpired(expiresAt: number | null): boolean {
  return expiresAt !== null && Date.now() >= expiresAt;
}

export async function signLocalHs256Jwt(
  email: string,
  roles: UserRole[],
  secret: string,
  expiresInSeconds = 8 * 3600
): Promise<string> {
  const cleanEmail = email.trim();
  if (!cleanEmail) {
    throw new Error('Email / identifiant utilisateur obligatoire.');
  }
  const secretBytes = new TextEncoder().encode(secret);
  if (secretBytes.length < 32) {
    throw new Error('JWT_SECRET doit contenir au moins 32 octets pour HS256.');
  }
  if (!globalThis.crypto?.subtle) {
    throw new Error('Web Crypto API (HMAC-SHA256) indisponible dans ce navigateur.');
  }

  const nowSec = Math.floor(Date.now() / 1000);
  const header = { alg: 'HS256', typ: 'JWT' };
  const payload = {
    sub: cleanEmail,
    email: cleanEmail,
    email_verified: true,
    preferred_username: cleanEmail,
    roles,
    iat: nowSec,
    exp: nowSec + expiresInSeconds,
  };

  const signingInput = `${base64UrlEncodeText(JSON.stringify(header))}.${base64UrlEncodeText(
    JSON.stringify(payload)
  )}`;

  const cryptoKey = await globalThis.crypto.subtle.importKey(
    'raw',
    secretBytes,
    { name: 'HMAC', hash: 'SHA-256' },
    false,
    ['sign']
  );

  const sigBuffer = await globalThis.crypto.subtle.sign(
    'HMAC',
    cryptoKey,
    new TextEncoder().encode(signingInput)
  );

  return `${signingInput}.${base64UrlEncodeBytes(new Uint8Array(sigBuffer))}`;
}

function extractNormalizedRoles(payload: Record<string, unknown>, clientId?: string): UserRole[] {
  const collected = new Set<UserRole>();

  const pushRaw = (val: unknown) => {
    if (typeof val !== 'string' || !val.trim()) {
      return;
    }
    const upper = val.trim().toUpperCase();
    const normalized = (upper.startsWith('ROLE_') ? upper : `ROLE_${upper}`) as UserRole;
    if (VALID_ROLES.has(normalized)) {
      collected.add(normalized);
    }
  };

  const pushArray = (arr: unknown) => {
    if (Array.isArray(arr)) {
      arr.forEach(pushRaw);
    }
  };

  pushArray(payload.roles);
  pushArray(payload.authorities);

  const realmAccess = payload.realm_access;
  if (realmAccess && typeof realmAccess === 'object') {
    pushArray((realmAccess as Record<string, unknown>).roles);
  }

  const resourceAccess = payload.resource_access;
  if (resourceAccess && typeof resourceAccess === 'object') {
    const resourceMap = resourceAccess as Record<string, unknown>;
    if (clientId && resourceMap[clientId] && typeof resourceMap[clientId] === 'object') {
      pushArray((resourceMap[clientId] as Record<string, unknown>).roles);
    }
    for (const entry of Object.values(resourceMap)) {
      if (entry && typeof entry === 'object') {
        pushArray((entry as Record<string, unknown>).roles);
      }
    }
  }

  return Array.from(collected);
}
