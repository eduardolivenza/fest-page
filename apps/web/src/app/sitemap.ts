import type { MetadataRoute } from 'next';
import { fetchAllProducts } from '@/lib/api';
import { SITE_URL } from '@/lib/site';

// Built on each request so new products show up without a new image.
export const dynamic = 'force-dynamic';

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const pages: MetadataRoute.Sitemap = [
    { url: `${SITE_URL}/`, changeFrequency: 'weekly', priority: 1 },
    { url: `${SITE_URL}/products`, changeFrequency: 'weekly', priority: 0.8 },
    { url: `${SITE_URL}/contact`, changeFrequency: 'yearly', priority: 0.5 },
  ];
  // If the API is down, still serve the fixed pages rather than an error.
  const products = await fetchAllProducts().catch((error: unknown) => {
    console.warn('sitemap: products unavailable', error);
    return [];
  });
  return [
    ...pages,
    ...products.map((p) => ({
      url: `${SITE_URL}/products/${encodeURIComponent(p.slug)}`,
      lastModified: new Date(p.updatedAt),
      changeFrequency: 'monthly' as const,
      priority: 0.7,
    })),
  ];
}
