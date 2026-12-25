import { APP_ENV } from './env';
import { ApiClientError, parseHttpFailureBody } from './api-error';

export interface HttpHandlers {
  getValidToken: () => Promise<string | null>;
  onUnauthorized?: () => void;
  onForbidden?: (err: ApiClientError) => void;
}

let handlers: HttpHandlers = {
  getValidToken: async () => null,
};

export function configureHttpClient(next: HttpHandlers): void {
  handlers = next;
}

function isBackendTarget(url: string): boolean {
  return (
    url.startsWith(APP_ENV.apiBaseUrl) ||
    url.startsWith(APP_ENV.marketingPrefixUrl) ||
    url.startsWith(APP_ENV.marketingActuatorUrl) ||
    url.startsWith(APP_ENV.gatewayActuatorUrl)
  );
}

export async function httpRequest<T>(
  url: string,
  options: {
    method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
    body?: unknown;
    headers?: Record<string, string>;
  } = {}
): Promise<T> {
  const method = options.method ?? 'GET';
  const headers: Record<string, string> = {
    Accept: 'application/json',
    ...options.headers,
  };

  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  if (isBackendTarget(url)) {
    headers['X-Correlation-Id'] =
      globalThis.crypto?.randomUUID?.() ??
      `fe-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;

    const token = await handlers.getValidToken();
    if (token && !headers.Authorization) {
      headers.Authorization = `Bearer ${token}`;
    }
  }

  const response = await fetch(url, {
    method,
    headers,
    body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
  });

  const text = await response.text();
  let parsedBody: unknown = null;
  if (text) {
    try {
      parsedBody = JSON.parse(text);
    } catch {
      parsedBody = text;
    }
  }

  if (!response.ok) {
    const apiError = parseHttpFailureBody(response.status, response.statusText, parsedBody);
    if (response.status === 401 && isBackendTarget(url)) {
      handlers.onUnauthorized?.();
    } else if (response.status === 403 && isBackendTarget(url)) {
      handlers.onForbidden?.(apiError);
    }
    throw apiError;
  }

  return (parsedBody ?? undefined) as T;
}
