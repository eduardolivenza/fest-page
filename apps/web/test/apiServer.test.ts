import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { fetchProduct } from '@/lib/api';

// On the server there is no window.
beforeEach(() => vi.stubGlobal('window', undefined));

afterEach(() => {
  vi.unstubAllGlobals();
  vi.unstubAllEnvs();
});

describe('web API helpers on the server', () => {
  it('call the api Service when API_INTERNAL_URL is set', async () => {
    vi.stubEnv('API_INTERNAL_URL', 'http://fest-descans-api:3001');
    const fetchMock = vi.fn().mockResolvedValue(new Response('{}', { status: 404 }));
    vi.stubGlobal('fetch', fetchMock);

    await fetchProduct('x');

    expect(fetchMock.mock.calls[0]![0]).toBe('http://fest-descans-api:3001/api/products/x');
  });

  it('fall back to the public URL without it', async () => {
    vi.stubEnv('API_INTERNAL_URL', '');
    const fetchMock = vi.fn().mockResolvedValue(new Response('{}', { status: 404 }));
    vi.stubGlobal('fetch', fetchMock);

    await fetchProduct('x');

    expect(fetchMock.mock.calls[0]![0]).not.toContain('fest-descans-api');
  });
});
