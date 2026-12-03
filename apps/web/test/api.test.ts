import { afterEach, describe, expect, it, vi } from 'vitest';
import { fetchAllProducts, fetchFaqs, fetchFeaturedProducts, fetchProduct, fetchProducts } from '@/lib/api';

const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status });

afterEach(() => vi.unstubAllGlobals());

describe('web API helpers', () => {
  it('fetchProducts asks for 24 items of a category', async () => {
    const fetchMock = vi.fn().mockResolvedValue(json({ data: [], total: 0, page: 1, pageSize: 24, totalPages: 0 }));
    vi.stubGlobal('fetch', fetchMock);

    await fetchProducts('MATTRESS');

    const url = new URL(fetchMock.mock.calls[0]![0], 'http://x');
    expect(url.pathname).toBe('/api/products');
    expect(url.searchParams.get('pageSize')).toBe('24');
    expect(url.searchParams.get('category')).toBe('MATTRESS');
  });

  it('fetchProducts returns an empty page when the API fails', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({}, 500)));
    expect(await fetchProducts()).toMatchObject({ data: [], total: 0 });
  });

  it('fetchFeaturedProducts returns the product list, or [] on error', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ data: [{ id: 'p1' }] })));
    expect(await fetchFeaturedProducts()).toEqual([{ id: 'p1' }]);

    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({}, 503)));
    expect(await fetchFeaturedProducts()).toEqual([]);
  });

  it('fetchProduct returns null for an unknown product', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ message: 'Product not found' }, 404)));
    expect(await fetchProduct('nope')).toBeNull();
  });

  it('fetchProduct throws when the API fails, so the page is not a 404', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ message: 'boom' }, 503)));
    await expect(fetchProduct('matalas')).rejects.toThrow('503');
  });

  it('fetchAllProducts walks every page at the API maximum page size', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(json({ data: [{ id: 'p1' }], total: 2, page: 1, pageSize: 50, totalPages: 2 }))
      .mockResolvedValueOnce(json({ data: [{ id: 'p2' }], total: 2, page: 2, pageSize: 50, totalPages: 2 }));
    vi.stubGlobal('fetch', fetchMock);

    expect(await fetchAllProducts()).toEqual([{ id: 'p1' }, { id: 'p2' }]);
    expect(fetchMock).toHaveBeenCalledTimes(2);
    const second = new URL(fetchMock.mock.calls[1]![0], 'http://x');
    expect(second.searchParams.get('page')).toBe('2');
    expect(second.searchParams.get('pageSize')).toBe('50');
  });

  it('fetchAllProducts keeps what it has when a page fails', async () => {
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValueOnce(json({ data: [{ id: 'p1' }], total: 60, page: 1, pageSize: 50, totalPages: 2 }))
        .mockResolvedValueOnce(json({}, 502)),
    );
    expect(await fetchAllProducts()).toEqual([{ id: 'p1' }]);
  });
});

describe('fetchFaqs', () => {
  it('returns the FAQ and throws when the API fails', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json([{ id: 'f1' }])));
    expect(await fetchFaqs()).toEqual([{ id: 'f1' }]);
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ message: 'boom' }, 500)));
    await expect(fetchFaqs()).rejects.toThrow('500');
  });
});
