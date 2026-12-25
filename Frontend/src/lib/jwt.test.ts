import { describe, expect, it } from 'vitest';
import {
  base64UrlEncodeText,
  decodeJwtClaims,
  isJwtExpired,
  signLocalHs256Jwt,
} from './jwt';

function makeUnsignedToken(payload: Record<string, unknown>): string {
  const header = base64UrlEncodeText(JSON.stringify({ alg: 'RS256', typ: 'JWT' }));
  const body = base64UrlEncodeText(JSON.stringify(payload));
  return `${header}.${body}.signature-stub`;
}

describe('jwt helpers', () => {
  it('extracts normalized roles from realm_access, resource_access, roles, and authorities', () => {
    const token = makeUnsignedToken({
      sub: 'user-123',
      email: 'seller@tijara.ma',
      email_verified: true,
      preferred_username: 'seller.ma',
      roles: ['seller'],
      authorities: ['ROLE_USER'],
      realm_access: { roles: ['offline_access', 'marketing_manager'] },
      resource_access: {
        'tijara-frontend': { roles: ['admin'] },
      },
      iss: 'http://localhost:8180/realms/tijara360',
      exp: Math.floor(Date.now() / 1000) + 600,
    });

    const decoded = decodeJwtClaims(token, 'tijara-frontend');
    expect(decoded.email).toBe('seller@tijara.ma');
    expect(decoded.username).toBe('seller.ma');
    expect(decoded.issuer).toBe('http://localhost:8180/realms/tijara360');
    expect(decoded.roles).toEqual(['ROLE_SELLER', 'ROLE_USER', 'ROLE_ADMIN']);
    expect(isJwtExpired(decoded.expiresAt)).toBe(false);
  });

  it('ignores unverified email and falls back to preferred_username or sub', () => {
    const token = makeUnsignedToken({
      sub: 'sub-999',
      email: 'spoofed@example.com',
      email_verified: false,
      preferred_username: 'verified-handle',
      roles: ['ROLE_SELLER'],
    });

    const decoded = decodeJwtClaims(token);
    expect(decoded.email).toBe('verified-handle');
    expect(decoded.username).toBe('verified-handle');
    expect(decoded.roles).toEqual(['ROLE_SELLER']);
  });

  it('detects expired tokens accurately', () => {
    const expired = makeUnsignedToken({
      sub: 'expired-user',
      exp: Math.floor(Date.now() / 1000) - 30,
    });

    const decoded = decodeJwtClaims(expired);
    expect(isJwtExpired(decoded.expiresAt)).toBe(true);
    expect(isJwtExpired(null)).toBe(false);
  });

  it('throws on malformed JWT strings', () => {
    expect(() => decodeJwtClaims('not-a-jwt')).toThrowError(/Format JWT invalide/);
  });

  it('rejects secrets shorter than 32 bytes when signing HS256 JWT', async () => {
    await expect(
      signLocalHs256Jwt('dev@tijara.ma', ['ROLE_SELLER'], 'too-short-secret')
    ).rejects.toThrowError(/32 octets/);
  });

  it('signs a valid HS256 JWT with Web Crypto and round-trips claims', async () => {
    const secret = 'this-is-a-local-dev-secret-at-least-32-bytes!';
    const token = await signLocalHs256Jwt(
      'admin@tijara.ma',
      ['ROLE_ADMIN', 'ROLE_SELLER'],
      secret,
      3600
    );

    expect(token.split('.')).toHaveLength(3);
    const decoded = decodeJwtClaims(token);
    expect(decoded.email).toBe('admin@tijara.ma');
    expect(decoded.roles).toEqual(['ROLE_ADMIN', 'ROLE_SELLER']);
    expect(isJwtExpired(decoded.expiresAt)).toBe(false);
  });
});
