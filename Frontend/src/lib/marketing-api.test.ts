import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiClientError, normalizeLocalDateTimeInput } from './api-error';
import { configureHttpClient, httpRequest } from './http-client';
import { marketingApi } from './marketing-api';

describe('api-error & datetime helpers', () => {
  it('appends :00 seconds to HTML datetime-local strings without seconds', () => {
    expect(normalizeLocalDateTimeInput('2026-12-25T14:30')).toBe('2026-12-25T14:30:00');
    expect(normalizeLocalDateTimeInput('2026-12-25T14:30:45')).toBe('2026-12-25T14:30:45');
    expect(normalizeLocalDateTimeInput('   ')).toBeNull();
    expect(normalizeLocalDateTimeInput(null)).toBeNull();
  });
});

describe('httpRequest & marketingApi', () => {
  const fetchMock = vi.fn<typeof fetch>();

  beforeEach(() => {
    vi.stubGlobal('fetch', fetchMock);
    configureHttpClient({
      getValidToken: async () => 'mock-jwt-token',
    });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    fetchMock.mockReset();
  });

  it('injects Authorization Bearer and X-Correlation-Id on Gateway API calls', async () => {
    fetchMock.mockResolvedValueOnce(
      new Response(JSON.stringify({ content: [], totalElements: 0 }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );

    await marketingApi.getCampaigns({
      status: 'ACTIVE',
      search: 'Ramadan',
      storeId: 7,
      page: 1,
      size: 20,
    });

    expect(fetchMock).toHaveBeenCalledTimes(1);
    const [calledUrl, init] = fetchMock.mock.calls[0]!;
    const parsedUrl = new URL(String(calledUrl));
    expect(parsedUrl.origin).toBe('http://localhost:8080');
    expect(parsedUrl.pathname).toBe('/api/v1/campaigns');
    expect(parsedUrl.searchParams.get('status')).toBe('ACTIVE');
    expect(parsedUrl.searchParams.get('search')).toBe('Ramadan');
    expect(parsedUrl.searchParams.get('storeId')).toBe('7');
    expect(parsedUrl.searchParams.get('page')).toBe('1');
    expect(parsedUrl.searchParams.get('size')).toBe('20');

    const headers = init?.headers as Record<string, string>;
    expect(headers.Authorization).toBe('Bearer mock-jwt-token');
    expect(headers['X-Correlation-Id']).toBeTruthy();
  });

  it('normalizes date range filters in getPublications', async () => {
    fetchMock.mockResolvedValueOnce(
      new Response(JSON.stringify({ content: [], totalElements: 0 }), { status: 200 })
    );

    await marketingApi.getPublications({
      platform: 'INSTAGRAM',
      from: '2026-12-26T09:00',
      to: '2026-12-31T18:45',
    });

    const [calledUrl] = fetchMock.mock.calls[0]!;
    const parsedUrl = new URL(String(calledUrl));
    expect(parsedUrl.pathname).toBe('/api/v1/publications');
    expect(parsedUrl.searchParams.get('platform')).toBe('INSTAGRAM');
    expect(parsedUrl.searchParams.get('from')).toBe('2026-12-26T09:00:00');
    expect(parsedUrl.searchParams.get('to')).toBe('2026-12-31T18:45:00');
  });

  it('handles 204 No Content without throwing JSON parse error', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }));
    await expect(marketingApi.deleteCampaign(42)).resolves.toBeUndefined();
  });

  it('parses structured backend ApiErrorResponse and triggers 403/401 handlers', async () => {
    const onUnauthorized = vi.fn();
    const onForbidden = vi.fn();
    configureHttpClient({
      getValidToken: async () => 'token',
      onUnauthorized,
      onForbidden,
    });

    fetchMock.mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          status: 400,
          error: 'Bad Request',
          message: 'Validation failed',
          validationErrors: { name: 'must not be blank' },
        }),
        { status: 400, headers: { 'Content-Type': 'application/json' } }
      )
    );

    try {
      await httpRequest('http://localhost:8080/api/v1/campaigns', {
        method: 'POST',
        body: { name: '' },
      });
      expect.unreachable('Expected ApiClientError');
    } catch (err) {
      expect(err).toBeInstanceOf(ApiClientError);
      const apiErr = err as ApiClientError;
      expect(apiErr.status).toBe(400);
      expect(apiErr.validationErrors).toEqual({ name: 'must not be blank' });
    }

    fetchMock.mockResolvedValueOnce(
      new Response(JSON.stringify({ status: 401, error: 'Unauthorized', message: 'Expired JWT' }), {
        status: 401,
      })
    );
    await expect(httpRequest('http://localhost:8080/api/v1/campaigns')).rejects.toThrowError(
      /Expired JWT/
    );
    expect(onUnauthorized).toHaveBeenCalledTimes(1);

    fetchMock.mockResolvedValueOnce(
      new Response(JSON.stringify({ status: 403, error: 'Forbidden', message: 'Admin only' }), {
        status: 403,
      })
    );
    await expect(httpRequest('http://localhost:8080/api/v1/campaigns')).rejects.toThrowError(
      /Admin only/
    );
    expect(onForbidden).toHaveBeenCalledTimes(1);
  });
});
