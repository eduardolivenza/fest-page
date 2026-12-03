import type { Faq, Product, PaginatedResponse } from '@festpage/types';

const PUBLIC_API_URL = process.env['NEXT_PUBLIC_API_URL'] ?? '';

/**
 * Where to reach the API. Browsers use the public URL (baked in at build time). Server-side code (sitemap,
 * page metadata) runs inside the cluster and uses API_INTERNAL_URL (runtime env, set by the Helm chart to the
 * api Service): the pod can't reach the public URL through Cloudflare.
 */
function apiUrl(): string {
  if (typeof window === 'undefined') return process.env['API_INTERNAL_URL'] || PUBLIC_API_URL;
  return PUBLIC_API_URL;
}

const EMPTY_PAGE: PaginatedResponse<Product> = { data: [], total: 0, page: 1, pageSize: 24, totalPages: 0 };

export async function fetchFeaturedProducts(): Promise<Product[]> {
  const res = await fetch(`${apiUrl()}/api/products?featured=true&pageSize=6`);
  if (!res.ok) return [];
  const json: PaginatedResponse<Product> = await res.json();
  return json.data;
}

export async function fetchProducts(category?: string): Promise<PaginatedResponse<Product>> {
  const params = new URLSearchParams({ pageSize: '24' });
  if (category) params.set('category', category);
  const res = await fetch(`${apiUrl()}/api/products?${params.toString()}`);
  if (!res.ok) return EMPTY_PAGE;
  return res.json();
}

/**
 * One product, or null if there is none with that slug. Any other failure throws: the product page then answers an
 * error (that search engines retry) instead of a 404 (that tells them the product is gone).
 */
export async function fetchProduct(slug: string): Promise<Product | null> {
  const res = await fetch(`${apiUrl()}/api/products/${encodeURIComponent(slug)}`);
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`fetchProduct: ${slug} answered ${res.status}`);
  return res.json();
}

/** The API's cap on pageSize for public product lists (ProductController.MAX_PAGE_SIZE). */
const MAX_PAGE_SIZE = 50;

/** Every published product, page by page. Stops at the first failed page and returns what it has. */
export async function fetchAllProducts(): Promise<Product[]> {
  const all: Product[] = [];
  for (let page = 1; ; page++) {
    const params = new URLSearchParams({ page: String(page), pageSize: String(MAX_PAGE_SIZE) });
    const res = await fetch(`${apiUrl()}/api/products?${params.toString()}`);
    if (!res.ok) {
      console.warn(`fetchAllProducts: page ${page} answered ${res.status}`);
      return all;
    }
    const json: PaginatedResponse<Product> = await res.json();
    all.push(...json.data);
    if (page >= json.totalPages || json.data.length === 0) return all;
  }
}

/** The FAQ, in order. Throws if the API fails (callers decide what to show without it). */
export async function fetchFaqs(): Promise<Faq[]> {
  const res = await fetch(`${apiUrl()}/api/faqs`);
  if (!res.ok) throw new Error(`fetchFaqs: answered ${res.status}`);
  return res.json();
}
