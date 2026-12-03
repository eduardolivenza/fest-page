import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import type { Product, ProductCategory } from '@festpage/types';
import { isLocale, localeAlternates } from '@/i18n/locale';
import { messages } from '@/i18n/messages';
import { fetchProducts } from '@/lib/api';
import { ProductsContent } from './_components/ProductsContent';

type Props = {
  params: Promise<{ locale: string }>;
  searchParams: Promise<{ category?: string | string[] }>;
};

// Category filters (?category=) are views of the same catalogue: one canonical URL per language.
export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale } = await params;
  if (!isLocale(locale)) return {};
  const p = messages[locale].products;
  return { title: p.metaTitle, description: p.metaDescription, alternates: localeAlternates(locale, '/products') };
}

// Rendered on each request with the products in the HTML (search engines and AI crawlers often don't run JavaScript).
export const dynamic = 'force-dynamic';

const CATEGORIES: readonly ProductCategory[] = ['BED', 'MATTRESS', 'PILLOW', 'ACCESSORY'];

export default async function ProductsPage({ params, searchParams }: Props) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  const { category } = await searchParams;
  const active = CATEGORIES.find((c) => c === category) ?? '';
  // API down: show the empty catalogue rather than an error page.
  const products: Product[] = await fetchProducts(active || undefined)
    .then((page) => page.data)
    .catch((error: unknown) => {
      console.warn('catalogue: products unavailable', error);
      return [];
    });
  return <ProductsContent products={products} activeCategory={active} />;
}
