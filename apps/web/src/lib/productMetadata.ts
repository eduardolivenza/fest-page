import type { Metadata } from 'next';
import type { Product } from '@festpage/types';
import { localeAlternates, localePath, OG_LOCALE } from '@/i18n/locale';
import { messages, type Locale } from '@/i18n/messages';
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
 * Title, description and share preview of a product page in `locale`: the product's text in that language where there
 * is one, the Spanish base text otherwise (see arch-i18n).
 */
export function productMetadata(product: Product, locale: Locale): Metadata {
  const p = localizeProduct(product, locale);
  const t = messages[locale].product;
  const description = p.description?.trim()
    ? summarize(p.description)
    : t.metaFallback.replace('{category}', t.categories[p.category]);
  const image = p.images[0];
  const path = `/products/${encodeURIComponent(p.slug)}`;
  return {
    title: p.name,
    description,
    alternates: localeAlternates(locale, path),
    openGraph: {
      type: 'website',
      siteName: 'Fest Descans',
      locale: OG_LOCALE[locale],
      title: p.name,
      description,
      url: localePath(locale, path),
      ...(image ? { images: [{ url: image.url, alt: image.alt ?? p.name }] } : {}),
    },
  };
}
