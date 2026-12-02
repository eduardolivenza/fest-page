import type { Metadata } from 'next';
import { Suspense } from 'react';
import { ProductsContent } from './_components/ProductsContent';

// Category filters (?category=) are views of the same catalogue: one canonical URL.
export const metadata: Metadata = { title: 'Catàleg', alternates: { canonical: '/products' } };

export default function ProductsPage() {
  return (
    <Suspense>
      <ProductsContent />
    </Suspense>
  );
}
