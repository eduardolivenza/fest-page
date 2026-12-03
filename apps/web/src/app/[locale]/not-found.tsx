'use client';

import Link from 'next/link';
import { useT } from '@/i18n';

export default function NotFound() {
  const { t, href } = useT();
  return (
    <div className="mx-auto max-w-6xl px-4 py-24 text-center">
      <h1 className="font-display text-4xl font-bold text-brand-blue-900">{t.notFound.title}</h1>
      <p className="mt-4 text-lg text-gray-600">{t.notFound.text}</p>
      <Link
        href={href('/products')}
        className="mt-8 inline-block rounded-lg bg-brand-blue-700 px-6 py-3 font-semibold text-white hover:bg-brand-blue-800"
      >
        {t.notFound.cta}
      </Link>
    </div>
  );
}
