import type { ApiErrorResponse } from '@/types/marketing';

export class ApiClientError extends Error {
  readonly status: number;
  readonly title: string;
  readonly validationErrors: Record<string, string> | null;

  constructor(
    status: number,
    title: string,
    message: string,
    validationErrors: Record<string, string> | null = null
  ) {
    super(message);
    this.status = status;
    this.title = title;
    this.validationErrors = validationErrors;
  }
}

export function extractApiError(err: unknown): ApiClientError {
  if (err instanceof ApiClientError) {
    return err;
  }
  if (err instanceof TypeError) {
    return new ApiClientError(
      0,
      'API Gateway / Backend inaccessible',
      'Impossible de joindre le service sur le port 8080. Verifiez que Eureka (8761), API Gateway (8080) et Marketing Service (8088) sont demarres.'
    );
  }
  const msg = err instanceof Error ? err.message : 'Erreur inattendue';
  return new ApiClientError(0, 'Erreur applicative', msg);
}

export function parseHttpFailureBody(
  status: number,
  statusText: string,
  body: unknown
): ApiClientError {
  if (body && typeof body === 'object') {
    const apiErr = body as Partial<ApiErrorResponse>;
    const message =
      (typeof apiErr.message === 'string' && apiErr.message.trim()) ||
      statusText ||
      `Erreur HTTP ${status}`;
    return new ApiClientError(
      apiErr.status ?? status,
      `${apiErr.status ?? status} — ${apiErr.error ?? defaultTitleForStatus(status)}`,
      message,
      apiErr.validationErrors ?? null
    );
  }

  if (typeof body === 'string' && body.trim()) {
    return new ApiClientError(
      status,
      `${status} — ${defaultTitleForStatus(status)}`,
      body
    );
  }

  return new ApiClientError(
    status,
    `${status} — ${defaultTitleForStatus(status)}`,
    statusText || `La requete a echoue avec le code ${status}`
  );
}

function defaultTitleForStatus(status: number): string {
  switch (status) {
    case 400:
      return 'Donnees invalides';
    case 401:
      return 'Non authentifie';
    case 403:
      return 'Acces refuse (RBAC)';
    case 404:
      return 'Ressource introuvable';
    case 409:
      return 'Conflit metier';
    case 503:
      return 'Service indisponible';
    default:
      return 'Erreur serveur';
  }
}

export function normalizeLocalDateTimeInput(value: string | null | undefined): string | null {
  if (!value) {
    return null;
  }
  const trimmed = value.trim();
  if (!trimmed) {
    return null;
  }
  return trimmed.length === 16 ? `${trimmed}:00` : trimmed;
}

export function toDateTimeLocalValue(isoValue: string | null | undefined): string {
  if (!isoValue) {
    return '';
  }
  return isoValue.length >= 16 ? isoValue.slice(0, 16) : isoValue;
}
