import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { isLocale, localeAlternates } from '@/i18n/locale';
import { fetchFeaturedProducts } from '@/lib/api';
import { faqJsonLd } from '@/lib/structuredData';
import { JsonLd } from '@/components/JsonLd';
import { HomeContent } from './_components/HomeContent';

type Props = { params: Promise<{ locale: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale } = await params;
  return isLocale(locale) ? { alternates: localeAlternates(locale, '/') } : {};
}

// Rendered on each request with the products in the HTML, so search engines and AI crawlers (which often don't run
// JavaScript) see them. Not at build time: CI has no API.
export const dynamic = 'force-dynamic';

export default async function HomePage({ params }: Props) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  // API down: the home page still renders, just without the featured row.
  const featured = await fetchFeaturedProducts().catch((error: unknown) => {
    console.warn('home: featured products unavailable', error);
    return [];
  });
  return (
    <>
      <JsonLd data={faqJsonLd(locale)} />
      <HomeContent featured={featured} />
    </>
  );
}
