'use client';

import Link from 'next/link';
import Image from 'next/image';
import { useT } from '@/i18n';
import { LanguageSwitcher } from './LanguageSwitcher';

/**
 * Always sticky. Phones (< sm): two compact rows, logo + language on top and the two buttons, half width each, below;
 * they don't fit next to the logo at 360 px. Larger screens: one row. "Catàleg" is an outlined button so it doesn't
 * read as part of the logo; "Contacte" the filled one. The logo goes to the home page.
 */
export function Navbar() {
  const { t, href } = useT();

  return (
    <header className="sticky top-0 z-40 border-b border-gray-100 bg-white/95 shadow-xs backdrop-blur-xs">
      <nav className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-y-2 px-4 py-2 sm:flex-nowrap sm:py-3 sm:gap-x-6">
        <Link href={href('/')} aria-label={t.nav.home} className="flex shrink-0 items-center">
          <Image src="/Logo.PNG" alt="Fest Descans" width={180} height={60} priority className="h-10 w-auto sm:h-[60px]" />
        </Link>
        <div className="sm:order-last">
          <LanguageSwitcher />
        </div>
        <div className="flex w-full gap-3 sm:ml-auto sm:w-auto">
          <Link
            href={href('/products')}
            className="flex-1 rounded-lg border-2 border-brand-blue-700 px-5 py-1.5 text-center sm:py-2 text-sm font-semibold text-brand-blue-700 transition-colors hover:bg-brand-blue-50 sm:flex-none"
          >
            {t.nav.catalog}
          </Link>
          <Link
            href={href('/contact')}
            className="flex-1 rounded-lg border-2 border-brand-blue-700 bg-brand-blue-700 px-5 py-1.5 text-center sm:py-2 text-sm font-semibold text-white transition-colors hover:border-brand-blue-800 hover:bg-brand-blue-800 sm:flex-none"
          >
            {t.nav.contact}
          </Link>
        </div>
      </nav>
    </header>
  );
}
