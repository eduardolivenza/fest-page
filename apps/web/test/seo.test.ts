import { afterEach, describe, expect, it, vi } from 'vitest';
import sitemap from '@/app/sitemap';
import robots from '@/app/robots';

const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status });

afterEach(() => vi.unstubAllGlobals());

describe('sitemap.xml', () => {
  it('lists the fixed pages and every product with its last change', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        json({
          data: [{ slug: 'matalas-visco', updatedAt: '2026-11-20T10:00:00Z' }],
          total: 1,
          page: 1,
          pageSize: 50,
          totalPages: 1,
        }),
      ),
    );

    const entries = await sitemap();

    expect(entries.map((e) => e.url)).toEqual([
      'https://festdescans.com/',
      'https://festdescans.com/es',
      'https://festdescans.com/products',
      'https://festdescans.com/es/products',
      'https://festdescans.com/contact',
      'https://festdescans.com/es/contact',
      'https://festdescans.com/products/matalas-visco',
      'https://festdescans.com/es/products/matalas-visco',
    ]);
    expect(entries[7]!.lastModified).toEqual(new Date('2026-11-20T10:00:00Z'));
    // Each entry names both language versions (hreflang).
    expect(entries[6]!.alternates).toEqual({
      languages: {
        ca: 'https://festdescans.com/products/matalas-visco',
        es: 'https://festdescans.com/es/products/matalas-visco',
      },
    });
  });

  it('still lists the fixed pages when the API is unreachable', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('fetch failed')));
    expect((await sitemap()).map((e) => e.url)).toHaveLength(6);
  });
});

describe('robots.txt', () => {
  it('allows everything and points to the sitemap', () => {
    expect(robots()).toEqual({
      rules: { userAgent: '*', allow: '/' },
      sitemap: 'https://festdescans.com/sitemap.xml',
    });
  });
});
