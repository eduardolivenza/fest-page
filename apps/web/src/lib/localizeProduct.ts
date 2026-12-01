import type { Product } from '@festpage/types';
import type { Locale } from '@/i18n/messages';

/**
 * The product with its name and description in the visitor's language. The base text is Spanish; other
 * languages come from `translations` and fall back to the Spanish text where a translation is missing.
 */
export function localizeProduct(product: Product, locale: Locale): Product {
  if (locale === 'es') return product;
  const translation = product.translations?.[locale];
  if (!translation) return product;
  return {
    ...product,
    name: translation.name || product.name,
    description: translation.description || product.description,
  };
}
