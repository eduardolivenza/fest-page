import type { ProductCardLabels } from '@festpage/ui';
import { messages, type Locale } from '@/i18n/messages';

/** The product card's texts (category, "featured", price format) in the page's language. */
export function productCardLabels(locale: Locale): ProductCardLabels {
  const p = messages[locale].product;
  return { categories: p.categories, featured: p.featured, numberLocale: locale === 'ca' ? 'ca-ES' : 'es-ES' };
}
