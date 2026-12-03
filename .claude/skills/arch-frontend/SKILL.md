---
name: arch-frontend
description: FestPage frontends (apps/web public site and apps/admin back office) — page structure, how data is fetched from the API, shared UI package, styling tokens, logos, Turnstile widget and frontend tests. Use when adding or changing a page or component in web or admin.
---

# FestPage — Frontends (`apps/web`, `apps/admin`)

Next.js App Router (Turbopack), React 19, Tailwind CSS 4, `output: 'standalone'` (Docker runs `apps/<app>/server.js`).

## Data fetching

- **web: on the server.** The public pages are async server components that fetch the products and pass them as props to the client components (`HomeContent`, `ProductsContent`, `ProductDetail`), so the products are in the HTML that search engines and AI crawlers read (most don't run JavaScript). These pages, `sitemap.xml` and `llms.txt` are `force-dynamic` (rendered per request: CI builds with no API). If the API fails, home and catalogue render without products; the product page answers a real 404 for an unknown slug and an error (that crawlers retry) if the API fails.
- **admin: in the browser**, in client components (`useEffect` + `useState`).

One helper per app:

- web: `src/lib/api.ts` (`fetchProducts`, `fetchFeaturedProducts`, `fetchAllProducts`, `fetchProduct`): lists return an empty page / `[]` on a non-OK response; `fetchProduct` returns `null` only for 404 and throws otherwise. Server-side calls go to `API_INTERNAL_URL` (the api Service), browser calls to `NEXT_PUBLIC_API_URL`.
- admin: `src/lib/api.ts` → `apiFetch<T>(path, init)`: adds `Authorization: Bearer <admin_token>`, sets JSON content type only when there is a body, returns `undefined` for 204, throws `Error(message)` with the API's message, and on **401 clears the token and redirects to `/login`**.

New API calls go through these helpers, not raw `fetch` in components. `NEXT_PUBLIC_API_URL` is inlined at **build time** (CI build arg), so changing it needs a new image.

## web structure

```
src/proxy.ts                 language in the URL: /es/... as is, /ca/... → 308 to unprefixed, rest rewritten to /ca/... (arch-i18n)
src/app/
  [locale]/layout.tsx        root layout (ca|es only, dynamicParams=false): <html lang>, metadata + share preview, shop JSON-LD, <LanguageProvider locale>, Navbar, Footer
  [locale]/page.tsx          server: fetches featured products + FAQ (API, edited in admin), FAQ JSON-LD → _components/HomeContent.tsx ('use client'); no FAQ → section hidden
  [locale]/products/page.tsx          server: reads ?category=, fetches → _components/ProductsContent.tsx
  [locale]/products/[slug]/page.tsx   server: fetches (react cache, shared with generateMetadata), product JSON-LD, notFound() → _components/ProductDetail.tsx
  [locale]/contact/page.tsx  'use client' (form + Turnstile); metadata in contact/layout.tsx
  [locale]/[...rest]/page.tsx + [locale]/not-found.tsx   404 for unknown URLs, in the page's language
  sitemap.ts, robots.ts, llms.txt/route.ts   for search engines and AI assistants (not per language; both languages inside)
src/components/  Navbar, Footer, LanguageSwitcher, Turnstile ('use client', they use useT()); JsonLd (server)
src/lib/store.ts            the shop's address, phone, hours, map, Google Business link (one place)
src/lib/structuredData.ts   schema.org JSON-LD per language: FurnitureStore, Product (+ Offer/AggregateOffer), FAQPage
src/i18n/        messages.ts, locale.ts (URL helpers) + LanguageProvider/useT (see arch-i18n)
public/.well-known/security.txt  (expires 2027-10-31, renew yearly)
```

Pattern for a page: `page.tsx` (under `app/[locale]/`) stays a **server component** that exports `generateMetadata` (with `alternates: localeAlternates(locale, path)`), fetches what the page shows and renders a client component from `_components/` that translates it (`useT()`). Internal links always go through `href()` from `useT()`. A component using `useSearchParams` must be inside `<Suspense>`.

## admin structure

Everything under `/dashboard` is client-side. `dashboard/layout.tsx` (sidebar on `md:` and up, **☰ Menú** in the header on phones, both from the one `NAV` list) checks `localStorage.admin_token` and redirects to `/login` if missing (the API still enforces auth on every call). Pages: dashboard, products (list/new/[id]/edit with `SizesEditor` and `ProductImagesEditor`: pictures are uploaded, deleted and reordered immediately via `/api/admin/products/{id}/images`, independent of the form's Save; new products redirect to their edit page to add pictures), contacts, faqs (**Preguntas**: the home page FAQ in Catalan and Spanish; add, edit, ↑/↓ reorder, delete), notifications (emails that receive every contact message), users (**Usuarios**, link shown only when `/me` says role ADMIN; the API enforces it), account (**Mi cuenta**: own name/email/password; stores the token the API returns). UI language: Spanish, hardcoded (no i18n in admin). Destructive actions use `confirm()` + disabled button while running (see products/contacts delete).

## Shared UI and styling

- `@festpage/ui` (`packages/ui`): `Button` (variants, `loading`), `Badge`, `Card`, `ProductCard`, `Spinner`. Prefer these over new one-off components; add to the package when used by both apps.
- `@festpage/types`: shared API shapes (`Product`, `PaginatedResponse`, `ContactRequest`…), must match what the API returns.
- Tailwind 4, configured in CSS (no `tailwind.config.*`): each app's `src/app/globals.css` does `@import 'tailwindcss'`, `@import '@festpage/config/theme.css'` and `@source '../../../../packages/ui/src'` (otherwise classes used only in `@festpage/ui` are not generated). PostCSS plugin `@tailwindcss/postcss`, no autoprefixer.
- Brand tokens in `packages/config/src/theme.css` (`@theme`): `brand-blue-*` (navy, #1B3566) and `brand-green-*` (lime, #8CC63F), `font-sans` (Inter), `font-display` (Montserrat). The same file keeps the v3 defaults v4 changed (border color gray-200, placeholder gray-400, pointer cursor on buttons). Fonts via Google Fonts `@import url(...)` at the **top** of `globals.css`.
- v4 class names: `shadow-xs` (old `shadow-sm`), `rounded-sm` (old `rounded`), `outline-hidden` (old `outline-none`), `bg-linear-to-*`, `shrink-*`. Bare `ring` is 1px: always write `ring-2` + a ring color. Supported browsers: Safari 16.4+, Chrome 111+, Firefox 128+.
- Logos in `apps/web/public/`: `Logo.PNG` for the navbar (light background), `LOGO_fest.png` for the footer (dark background; don't apply `brightness-0 invert`).
- Images: product pictures are absolute URLs (uploaded ones: `https://api.festdescans.com/media/...`, served by the api); rendered with plain `<img>`. `next/image` `remotePatterns` allows any https host. `apiFetch` leaves the Content-Type to the browser for `FormData` bodies (multipart uploads); `lib/prepareImage.ts` downscales pictures before upload.

## Turnstile

`src/components/Turnstile.tsx` (explicit render, `forwardRef` with `reset()`). Rendered only when `NEXT_PUBLIC_TURNSTILE_SITE_KEY` is set (CI default = festdescans.com widget). The submit button stays disabled until a token arrives; reset the widget after a failed submit (tokens are single-use).

## Tests

`apps/<app>/test/*.test.ts(x)`, Vitest + jsdom + Testing Library, `pnpm --filter @festpage/<app> test`. `test/setup.ts` restores jsdom's `localStorage` (Node 25+ has its own) — keep it. Mock `fetch` with `vi.stubGlobal` and return a **new** `Response` per call (bodies are single-use). Pages reading env at import time need `vi.resetModules()` + dynamic `import()` after `vi.stubEnv`. New pages/components with behaviour (forms, API calls, destructive actions) get a test.

Phone layout: every page must work at 360 px; the Playwright check in `e2e/` (`pnpm e2e`, after a build) enforces it in the PR checks. Spec, patterns and how to add a page: skill `arch-mobile`.
