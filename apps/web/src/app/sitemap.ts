import type { MetadataRoute } from 'next';
import { LOCALES, localePath } from '@/i18n/locale';
import { fetchAllProducts } from '@/lib/api';
import { SITE_URL } from '@/lib/site';

// Built on each request so new products show up without a new image.
export const dynamic = 'force-dynamic';

type Entry = MetadataRoute.Sitemap[number];

/** One entry per language for `path`, each listing every language version (hreflang) for search engines. */
function localized(path: string, extra: Omit<Entry, 'url' | 'alternates'>): Entry[] {
  const languages = Object.fromEntries(LOCALES.map((l) => [l, `${SITE_URL}${localePath(l, path)}`]));
  return LOCALES.map((l) => ({ url: `${SITE_URL}${localePath(l, path)}`, alternates: { languages }, ...extra }));
}

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const pages: MetadataRoute.Sitemap = [
    ...localized('/', { changeFrequency: 'weekly', priority: 1 }),
    ...localized('/products', { changeFrequency: 'weekly', priority: 0.8 }),
    ...localized('/contact', { changeFrequency: 'yearly', priority: 0.5 }),
  ];
  // If the API is down, still serve the fixed pages rather than an error.
  const products = await fetchAllProducts().catch((error: unknown) => {
    console.warn('sitemap: products unavailable', error);
    return [];
  });
  return [
    ...pages,
    ...products.flatMap((p) =>
      localized(`/products/${encodeURIComponent(p.slug)}`, {
        lastModified: new Date(p.updatedAt),
        changeFrequency: 'monthly',
        priority: 0.7,
      }),
    ),
  ];
}
