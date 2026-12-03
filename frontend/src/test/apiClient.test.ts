import { describe, expect, it, vi } from 'vitest';
import { http, HttpResponse } from 'msw';
import { ApiClientError, apiRequest, configureApiClient } from '../api/client';
import { server } from '../mocks/server';

describe('API client envelope, 401 and 503 handling', () => {
  it('attaches Bearer token and unwraps {data, error} envelope', async () => {
    let seenAuth: string | null = null;
    server.use(
      http.get('*/api/v1/me', ({ request }) => {
        seenAuth = request.headers.get('Authorization');
        return HttpResponse.json({
          data: { id: 'u1', name: 'Rahim', email: 'r@example.com', language: 'EN', farmIds: [] },
          error: null,
        });
      }),
    );

    configureApiClient({
      getToken: () => 'tok-123',
      onUnauthorized: () => {},
    });

    const me = await apiRequest<{ id: string; name: string }>('/me');
    expect(seenAuth).toBe('Bearer tok-123');
    expect(me.name).toBe('Rahim');
  });

  it('invokes onUnauthorized callback and throws ApiClientError on 401', async () => {
    const onUnauthorized = vi.fn();
    configureApiClient({
      getToken: () => 'expired-token',
      onUnauthorized,
    });

    server.use(
      http.get('*/api/v1/farms', () =>
        HttpResponse.json(
          { data: null, error: { code: 'UNAUTHORIZED', message: 'Expired' } },
          { status: 401 },
        ),
      ),
    );

    await expect(apiRequest('/farms')).rejects.toMatchObject({
      name: 'ApiClientError',
      code: 'UNAUTHORIZED',
      status: 401,
    });
    expect(onUnauthorized).toHaveBeenCalledTimes(1);
  });

  it('preserves fallbackText on HTTP 503 AI_UNAVAILABLE', async () => {
    configureApiClient({
      getToken: () => 'tok-123',
      onUnauthorized: () => {},
    });

    server.use(
      http.post('*/api/v1/farms/f1/assistant/ask', () =>
        HttpResponse.json(
          {
            data: { fallbackText: 'Check the guides and contact a vet.' },
            error: { code: 'AI_UNAVAILABLE', message: 'Quota exceeded' },
          },
          { status: 503 },
        ),
      ),
    );

    try {
      await apiRequest('/farms/f1/assistant/ask', { method: 'POST', body: { question: 'cow?' } });
      expect.fail('Expected ApiClientError');
    } catch (err) {
      expect(err).toBeInstanceOf(ApiClientError);
      const apiErr = err as ApiClientError;
      expect(apiErr.status).toBe(503);
      expect(apiErr.code).toBe('AI_UNAVAILABLE');
      expect(apiErr.fallbackText).toBe('Check the guides and contact a vet.');
    }
  });
});
