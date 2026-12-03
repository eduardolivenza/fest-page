import type { Metadata } from 'next';
import type { Product, ProductCategory } from '@festpage/types';
import { fetchProducts } from '@/lib/api';
import { ProductsContent } from './_components/ProductsContent';

// Category filters (?category=) are views of the same catalogue: one canonical URL.
export const metadata: Metadata = {
  title: 'Catàleg de llits, matalassos i coixins',
  description:
    'Catàleg de Fest Descans a Valls: matalassos viscoelàstics, de làtex i de molles ensacades, llits, canapès, somiers articulats i coixins. Vine a provar-los a la botiga.',
  alternates: { canonical: '/products' },
};

// Rendered on each request with the products in the HTML (search engines and AI crawlers often don't run JavaScript).
export const dynamic = 'force-dynamic';

const CATEGORIES: readonly ProductCategory[] = ['BED', 'MATTRESS', 'PILLOW', 'ACCESSORY'];

export default async function ProductsPage({ searchParams }: { searchParams: Promise<{ category?: string | string[] }> }) {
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
