import { NextResponse, type NextRequest } from 'next/server';
import { unprefixedPath } from '@/i18n/locale';

/**
 * Language in the URL (see src/i18n/locale.ts). Pages live in app/[locale]; Catalan is served without a prefix:
 * - `/es/...` is Spanish, served as is;
 * - `/ca/...` (the Catalan pages' internal address) redirects to the public, unprefixed URL, so there are no
 *   duplicates for search engines;
 * - anything else is Catalan: rewritten to `/ca/...` (the browser keeps the URL it asked for).
 */
export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl;
  if (pathname === '/es' || pathname.startsWith('/es/')) return NextResponse.next();
  const url = request.nextUrl.clone();
  if (pathname === '/ca' || pathname.startsWith('/ca/')) {
    url.pathname = unprefixedPath(pathname);
    return NextResponse.redirect(url, 308);
  }
  url.pathname = pathname === '/' ? '/ca' : `/ca${pathname}`;
  return NextResponse.rewrite(url);
}

export const config = {
  // Not for Next's own files nor for files with an extension (public/ pictures, robots.txt, sitemap.xml, llms.txt,
  // .well-known/security.txt): those are the same in every language.
  matcher: ['/((?!_next/|.*\\.[^/]+$).*)'],
};
