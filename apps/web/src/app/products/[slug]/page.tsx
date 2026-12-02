import type { Metadata } from 'next';
import { fetchProduct } from '@/lib/api';
import { productMetadata } from '@/lib/productMetadata';
import { ProductDetail } from './_components/ProductDetail';

export async function generateMetadata({ params }: { params: Promise<{ slug: string }> }): Promise<Metadata> {
  const { slug } = await params;
  const product = await fetchProduct(slug).catch((error: unknown) => {
    console.warn(`product metadata: ${slug} unavailable`, error);
    return null;
  });
  // Unknown product or API down: keep the site-wide title and description.
  if (!product) return { alternates: { canonical: `/products/${encodeURIComponent(slug)}` } };
  return productMetadata(product);
}

export default function ProductPage() {
  return <ProductDetail />;
}
