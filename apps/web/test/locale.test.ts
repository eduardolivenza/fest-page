import { describe, expect, it } from 'vitest';
import { NextRequest } from 'next/server';
import { localeAlternates, localePath, unprefixedPath } from '@/i18n/locale';
import { config, proxy } from '@/proxy';

describe('locale paths', () => {
  it('leaves Catalan unprefixed and puts Spanish under /es', () => {
    expect(localePath('ca', '/products?category=BED')).toBe('/products?category=BED');
    expect(localePath('es', '/products?category=BED')).toBe('/es/products?category=BED');
    expect(localePath('es', '/')).toBe('/es');
  });

  it('strips the language prefix', () => {
    expect(unprefixedPath('/es/products/x')).toBe('/products/x');
    expect(unprefixedPath('/es')).toBe('/');
    expect(unprefixedPath('/ca/contact')).toBe('/contact');
    expect(unprefixedPath('/escales')).toBe('/escales');
  });

  it('gives every page its canonical URL and both language versions', () => {
    expect(localeAlternates('es', '/contact')).toEqual({
      canonical: '/es/contact',
      languages: { ca: '/contact', es: '/es/contact', 'x-default': '/contact' },
    });
  });
});

describe('proxy', () => {
  const run = (path: string) => proxy(new NextRequest(`https://festdescans.com${path}`));

  it('serves unprefixed URLs as the Catalan pages', () => {
    expect(run('/products?category=BED').headers.get('x-middleware-rewrite')).toBe(
      'https://festdescans.com/ca/products?category=BED',
    );
    expect(run('/').headers.get('x-middleware-rewrite')).toBe('https://festdescans.com/ca');
  });

  it('serves /es as is', () => {
    const res = run('/es/products');
    expect(res.headers.get('x-middleware-rewrite')).toBeNull();
    expect(res.headers.get('location')).toBeNull();
  });

  it('redirects /ca URLs to the public Catalan URL', () => {
    const res = run('/ca/products/x');
    expect(res.status).toBe(308);
    expect(res.headers.get('location')).toBe('https://festdescans.com/products/x');
  });

  it('skips files: pictures, robots.txt, sitemap.xml, llms.txt', () => {
    const matcher = new RegExp(`^${config.matcher[0]}$`);
    for (const file of ['/store/facade-1.jpg', '/robots.txt', '/sitemap.xml', '/llms.txt', '/.well-known/security.txt', '/_next/static/x']) {
      expect(matcher.test(file), file).toBe(false);
    }
    for (const page of ['/', '/products', '/es/products/colchon-visco']) expect(matcher.test(page), page).toBe(true);
  });
});
