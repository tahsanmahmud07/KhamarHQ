import type { ApiEnvelope, ErrorCode } from './types';

const REQUEST_TIMEOUT_MS = 90_000;
const WAKING_THRESHOLD_MS = 7_000;

function isLocalhostContext(url: string): boolean {
  if (typeof window !== 'undefined') {
    const host = window.location.hostname;
    if (host === 'localhost' || host === '127.0.0.1') {
      return true;
    }
  }
  try {
    const parsed = new URL(url, 'http://placeholder.local');
    return parsed.hostname === 'localhost' || parsed.hostname === '127.0.0.1';
  } catch {
    return false;
  }
}

export class ApiClientError extends Error {
  readonly code: ErrorCode;
  readonly status: number;
  readonly fallbackText?: string;

  constructor(code: ErrorCode, message: string, status: number, fallbackText?: string) {
    super(message);
    this.name = 'ApiClientError';
    this.code = code;
    this.status = status;
    this.fallbackText = fallbackText;
  }
}

let tokenGetter: () => string | null = () => null;
let unauthorizedHandler: () => void = () => {};
let wakingListener: (waking: boolean) => void = () => {};
let activeSlowRequests = 0;

export function configureApiClient(options: {
  getToken: () => string | null;
  onUnauthorized: () => void;
  onWakingChange?: (waking: boolean) => void;
}): void {
  tokenGetter = options.getToken;
  unauthorizedHandler = options.onUnauthorized;
  if (options.onWakingChange) {
    wakingListener = options.onWakingChange;
  }
}

export function getApiBaseUrl(): string {
  const configured = import.meta.env.VITE_API_BASE_URL;
  if (configured && configured.trim().length > 0) {
    const trimmed = configured.trim().replace(/\/+$/, '');
    return trimmed.endsWith('/api/v1') ? trimmed : `${trimmed}/api/v1`;
  }
  return '/api/v1';
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'DELETE';
  body?: unknown;
  auth?: boolean;
  timeoutMs?: number;
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, auth = true, timeoutMs = REQUEST_TIMEOUT_MS } = options;
  const headers: Record<string, string> = {
    Accept: 'application/json',
  };
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (auth) {
    const token = tokenGetter();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
  }

  const url = `${getApiBaseUrl()}${path.startsWith('/') ? path : `/${path}`}`;
  const controller = new AbortController();
  let markedSlow = false;
  const slowTimer = isLocalhostContext(url)
    ? null
    : setTimeout(() => {
        markedSlow = true;
        activeSlowRequests += 1;
        wakingListener(true);
      }, WAKING_THRESHOLD_MS);
  const timeoutTimer = setTimeout(() => controller.abort(), timeoutMs);

  try {
    const response = await fetch(url, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal: controller.signal,
    });

    if (response.status === 401 && auth) {
      unauthorizedHandler();
    }

    let envelope: ApiEnvelope<T> | null = null;
    try {
      envelope = (await response.json()) as ApiEnvelope<T>;
    } catch {
      envelope = null;
    }

    if (!response.ok || envelope?.error) {
      const code: ErrorCode =
        envelope?.error?.code ??
        (response.status === 401
          ? 'UNAUTHORIZED'
          : response.status === 403
            ? 'FORBIDDEN'
            : response.status === 404
              ? 'NOT_FOUND'
              : response.status === 422
                ? 'UNSUPPORTED_SPECIES'
                : response.status === 429
                  ? 'TOO_MANY_ATTEMPTS'
                  : response.status === 503
                    ? 'AI_UNAVAILABLE'
                    : 'INTERNAL');

      const fallbackObj = envelope?.data as { fallbackText?: string } | null | undefined;
      const fallbackText =
        response.status === 503 && fallbackObj && typeof fallbackObj.fallbackText === 'string'
          ? fallbackObj.fallbackText
          : undefined;

      throw new ApiClientError(
        code,
        envelope?.error?.message ?? `HTTP ${response.status}`,
        response.status,
        fallbackText,
      );
    }

    if (!envelope || envelope.data === null || envelope.data === undefined) {
      throw new ApiClientError('INTERNAL', 'Empty response payload', response.status);
    }

    return envelope.data;
  } catch (err) {
    if (err instanceof ApiClientError) {
      throw err;
    }
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw new ApiClientError('TIMEOUT', 'Request timed out', 0);
    }
    throw new ApiClientError('NETWORK', 'Network error', 0);
  } finally {
    if (slowTimer !== null) {
      clearTimeout(slowTimer);
    }
    clearTimeout(timeoutTimer);
    if (markedSlow) {
      activeSlowRequests = Math.max(0, activeSlowRequests - 1);
      if (activeSlowRequests === 0) {
        wakingListener(false);
      }
    }
  }
}
