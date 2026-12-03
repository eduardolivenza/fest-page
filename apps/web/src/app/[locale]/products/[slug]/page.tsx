import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { cache } from 'react';
import { isLocale, localeAlternates } from '@/i18n/locale';
import { fetchProduct } from '@/lib/api';
import { productMetadata } from '@/lib/productMetadata';
import { productJsonLd } from '@/lib/structuredData';
import { JsonLd } from '@/components/JsonLd';
import { ProductDetail } from './_components/ProductDetail';

type Props = { params: Promise<{ locale: string; slug: string }> };

/** One API call per request, shared by the metadata and the page. */
const loadProduct = cache((slug: string) => fetchProduct(slug));

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale, slug } = await params;
  if (!isLocale(locale)) return {};
  const product = await loadProduct(slug).catch((error: unknown) => {
    console.warn(`product metadata: ${slug} unavailable`, error);
    return null;
  });
  // Unknown product or API down: keep the site-wide title and description.
  if (!product) return { alternates: localeAlternates(locale, `/products/${encodeURIComponent(slug)}`) };
  return productMetadata(product, locale);
}

export default async function ProductPage({ params }: Props) {
  const { locale, slug } = await params;
  if (!isLocale(locale)) notFound();
  // Rendered on the server so the product is in the HTML; unknown products answer a real 404.
  const product = await loadProduct(slug);
  if (!product) notFound();
  return (
    <>
      <JsonLd data={productJsonLd(product, locale)} />
      <ProductDetail product={product} />
    </>
  );
}
