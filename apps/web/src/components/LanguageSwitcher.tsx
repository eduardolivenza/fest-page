'use client';

import { Suspense } from 'react';
import { usePathname, useSearchParams } from 'next/navigation';
import { useT, type Locale } from '@/i18n';
import { LOCALES, localePath, unprefixedPath } from '@/i18n/locale';

/**
 * Links to the same page in the other language (`/products` ↔ `/es/products`), keeping the query (?category=).
 * Plain links, not buttons: search engines follow them to the other language.
 */
function Links({ search }: { search: string }) {
  const { locale } = useT();
  // The server may see the rewritten path (/ca/products), the browser the public one (/products): same result.
  const path = unprefixedPath(usePathname() ?? '/');
  const target = (l: Locale) => localePath(l, path) + (search ? `?${search}` : '');

  return (
    <div className="flex items-center gap-1 text-xs font-bold tracking-wider">
      {LOCALES.map((l, i) => (
        <span key={l} className="flex items-center gap-1">
          {i > 0 && <span className="text-gray-300">|</span>}
          <a
            href={target(l)}
            hrefLang={l}
            lang={l}
            aria-current={l === locale ? 'page' : undefined}
            aria-label={l === 'ca' ? 'Català' : 'Español'}
            className={l === locale ? 'text-brand-blue-700' : 'text-gray-400 transition-colors hover:text-gray-600'}
          >
            {l.toUpperCase()}
          </a>
        </span>
      ))}
    </div>
  );
}

function LinksWithQuery() {
  return <Links search={useSearchParams().toString()} />;
}

export function LanguageSwitcher() {
  // useSearchParams needs a Suspense boundary on prerendered pages (contact); the fallback drops the query.
  return (
    <Suspense fallback={<Links search="" />}>
      <LinksWithQuery />
    </Suspense>
  );
}
