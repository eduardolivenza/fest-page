import type { Metadata } from 'next';
import { fetchFeaturedProducts } from '@/lib/api';
import { faqJsonLd } from '@/lib/structuredData';
import { JsonLd } from '@/components/JsonLd';
import { HomeContent } from './_components/HomeContent';

export const metadata: Metadata = { alternates: { canonical: '/' } };

// Rendered on each request with the products in the HTML, so search engines and AI crawlers (which often don't run
// JavaScript) see them. Not at build time: CI has no API.
export const dynamic = 'force-dynamic';

export default async function HomePage() {
  // API down: the home page still renders, just without the featured row.
  const featured = await fetchFeaturedProducts().catch((error: unknown) => {
    console.warn('home: featured products unavailable', error);
    return [];
  });
  return (
    <>
      <JsonLd data={faqJsonLd()} />
      <HomeContent featured={featured} />
    </>
  );
}
