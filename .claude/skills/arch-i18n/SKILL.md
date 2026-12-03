---
name: arch-i18n
description: How Catalan/Spanish works in the FestPage public site (apps/web) — language in the URL (Catalan unprefixed, Spanish under /es) via src/proxy.ts and app/[locale], hreflang/canonical metadata, the single messages file, the useT() hook with href(), and the language switcher. Use when adding or changing any user-visible text, page or link in apps/web.
---

# FestPage — i18n Architecture

Languages: **Catalan (ca)**, the default, and **Spanish (es)**. The admin app is Spanish-only and does not use this.

## Language in the URL

| URL | Language | How |
|---|---|---|
| `/`, `/products`, `/products/<slug>`, `/contact` | Catalan | `src/proxy.ts` **rewrites** to `/ca/...` (browser keeps the URL) |
| `/es`, `/es/products`, `/es/products/<slug>`, `/es/contact` | Spanish | served as is |
| `/ca/...` | — | **308** to the unprefixed URL (no duplicate pages for search engines) |
| files (`*.jpg`, `robots.txt`, `sitemap.xml`, `llms.txt`, `.well-known/*`), `/_next/*` | — | not touched (proxy `matcher`) |

Pages live in `apps/web/src/app/[locale]/`; `[locale]/layout.tsx` is the **root layout** (`<html lang={locale}>`), with
`generateStaticParams` = ca/es and `dynamicParams = false`, so any other first segment is a 404. Unknown URLs inside a
language hit `[locale]/[...rest]/page.tsx` → `notFound()` → `[locale]/not-found.tsx` (translated). Catalan URLs are the
ones that existed before Spanish had its own (keep them stable: they are indexed).

No language detection (Accept-Language, cookies): the URL alone decides, so every URL always shows the same language to
people and crawlers. Product slugs are shared by both languages. A slug or page path must not contain a dot (the proxy
treats those as files).

Helpers in `src/i18n/locale.ts` (server and browser): `localePath(locale, path)` (`/products?x` → `/es/products?x`),
`unprefixedPath(path)`, `localeAlternates(locale, path)` → `{ canonical, languages: { ca, es, 'x-default' } }`,
`isLocale`, `LOCALES`, `OG_LOCALE`. Paths passed to them are the Catalan (unprefixed) ones.

## Search engines

- Every page's `generateMetadata` returns `alternates: localeAlternates(locale, path)`: canonical + `hreflang` for ca, es
  and x-default (Catalan). Titles, descriptions and Open Graph (`ca_ES`/`es_ES`) come from `messages[locale]`.
- `sitemap.ts` lists every page in both languages with `alternates.languages`.
- JSON-LD (`lib/structuredData.ts`) takes the locale: texts and URLs of that language.
- `llms.txt` is one bilingual file.

## Texts: single source of truth

All translatable strings live in **one file**, `apps/web/src/i18n/messages.ts`, `messages.ca` / `messages.es`:
`meta`, `notFound`, `nav`, `footer`, `home` (hero, categories, featured, gallery, about, faq title, brandStrip), `contact`,
`products` (incl. `metaTitle`/`metaDescription`), `product`.

Adding a string: add it to **both** `ca` and `es`. `apps/web/test/messages.test.ts` checks both have exactly the same
keys and no empty strings (it doesn't look inside arrays: use objects, like `home.faq.items`).

## FAQ content

The FAQ questions and answers are **not** in `messages.ts`: they are in the database (`/api/faqs`, both languages per
question) and edited in the admin (**Preguntas**). The home page fetches them on the server and passes only the page's
language to the browser; `faqJsonLd(locale, faqs)` and `llms.txt` use the same data.

## Product content (names and descriptions)

Product text comes from the API, not from `messages.ts`. `Product.name`/`description` are the **Spanish** base text;
`Product.translations` holds other languages (`{ ca: { name, description } }`, edited in the admin as "Nombre/Descripción
(catalán)"). `apps/web/src/lib/localizeProduct.ts` picks the page's language field by field and falls back to Spanish;
use it wherever product text is rendered or put in metadata. Supported translation locales: `Product.TRANSLATION_LOCALES`
in the api (adding one: that set, the `translations` type in `packages/types`, the admin form fields; no schema change).

## In components

`src/i18n/index.tsx`: `<LanguageProvider locale>` (the root layout passes the URL's language) and
`useT()` → `{ t, locale, href }`. `t` is typed as the Catalan shape. **Every internal link goes through `href()`**
(`href('/products?category=BED')` → `/es/products?category=BED` on Spanish pages):

```tsx
'use client';
import Link from 'next/link';
import { useT } from '@/i18n';

export function MyComponent() {
  const { t, href } = useT();
  return <Link href={href('/products')}>{t.nav.catalog}</Link>;
}
```

Server components can't use `useT()`: take `locale` from `params` (validate with `isLocale`) and read `messages[locale]`.

`src/components/LanguageSwitcher.tsx`: plain `<a hreflang>` links to the same page in the other language, keeping the
query (`useSearchParams` in `<Suspense>`; the fallback, used on the prerendered contact page, drops it). It reads
`usePathname()` through `unprefixedPath()`, so the server's rewritten path (`/ca/...`) and the browser's (`/...`) give
the same link (no hydration mismatch).

## Adding a language

Add it to `Locale`/`messages`, `LOCALES`, `isLocale`, `OG_LOCALE`, the proxy (served as is, like `/es`), the switcher
label, and `TRANSLATION_LOCALES` in the api if products get their own text.
