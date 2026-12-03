import type { Locale } from './messages';

/**
 * Language in the URL: Catalan (the default) has no prefix (`/products`), Spanish lives under `/es` (`/es/products`).
 * src/proxy.ts rewrites unprefixed URLs to the `ca` value of `app/[locale]`. Safe on the server and in the browser.
 */
export const LOCALES: readonly Locale[] = ['ca', 'es'];
export const DEFAULT_LOCALE: Locale = 'ca';

export function isLocale(value: string | undefined): value is Locale {
  return value === 'ca' || value === 'es';
}

/** The public URL of `path` (a Catalan, unprefixed path that may carry a query) in `locale`. */
export function localePath(locale: Locale, path: string): string {
  if (locale === DEFAULT_LOCALE) return path;
  return path === '/' ? `/${locale}` : path.startsWith('/?') ? `/${locale}${path.slice(1)}` : `/${locale}${path}`;
}

/** `path` without its language prefix: `/es/products` → `/products`, `/es` → `/`. */
export function unprefixedPath(path: string): string {
  const match = /^\/(ca|es)(\/.*)?$/.exec(path);
  if (!match) return path;
  return match[2] ?? '/';
}

/** Canonical URL of a page in `locale`, plus its versions in every language (hreflang) for search engines. */
export function localeAlternates(locale: Locale, path: string) {
  return {
    canonical: localePath(locale, path),
    languages: {
      ...Object.fromEntries(LOCALES.map((l) => [l, localePath(l, path)])),
      'x-default': localePath(DEFAULT_LOCALE, path),
    },
  };
}

/** Open Graph locale codes. */
export const OG_LOCALE: Record<Locale, string> = { ca: 'ca_ES', es: 'es_ES' };
