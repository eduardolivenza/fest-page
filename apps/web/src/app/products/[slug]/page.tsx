import type { Metadata } from 'next';
import { ProductDetail } from './_components/ProductDetail';

export async function generateMetadata({ params }: { params: Promise<{ slug: string }> }): Promise<Metadata> {
  const { slug } = await params;
  return { alternates: { canonical: `/products/${encodeURIComponent(slug)}` } };
}

export default function ProductPage() {
  return <ProductDetail />;
}
