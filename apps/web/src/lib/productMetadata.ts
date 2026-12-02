import type { Metadata } from 'next';
import type { Product } from '@festpage/types';
import { messages } from '@/i18n/messages';
import { localizeProduct } from '@/lib/localizeProduct';

/** Search engines show about this many characters of a description. */
const MAX_DESCRIPTION = 155;

function summarize(text: string): string {
  const flat = text.replace(/\s+/g, ' ').trim();
  if (flat.length <= MAX_DESCRIPTION) return flat;
  const cut = flat.slice(0, MAX_DESCRIPTION - 1);
  const lastSpace = cut.lastIndexOf(' ');
  return `${(lastSpace > 80 ? cut.slice(0, lastSpace) : cut).replace(/[\s.,;:]+$/, '')}…`;
}

/**
 * Title, description and share preview of a product page. Metadata is always Catalan (see arch-i18n):
 * the Catalan translation where there is one, the Spanish base text otherwise.
 */
export function productMetadata(product: Product): Metadata {
  const p = localizeProduct(product, 'ca');
  const t = messages.ca.product;
  const description = p.description?.trim()
    ? summarize(p.description)
    : t.metaFallback.replace('{category}', t.categories[p.category]);
  const image = p.images[0];
  return {
    title: p.name,
    description,
    alternates: { canonical: `/products/${encodeURIComponent(p.slug)}` },
    openGraph: {
      type: 'website',
      siteName: 'Fest Descans',
      locale: 'ca_ES',
      title: p.name,
      description,
      url: `/products/${encodeURIComponent(p.slug)}`,
      ...(image ? { images: [{ url: image.url, alt: image.alt ?? p.name }] } : {}),
    },
  };
}
