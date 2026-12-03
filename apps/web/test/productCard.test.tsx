import { afterEach, describe, expect, it } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import type { Product } from '@festpage/types';
import { LanguageProvider, type Locale } from '@/i18n';
import { ProductsContent } from '@/app/[locale]/products/_components/ProductsContent';

const product = {
  id: 'p1',
  name: 'Colchón Visco',
  slug: 'colchon-visco',
  description: null,
  price: 1299.9,
  category: 'MATTRESS',
  images: [],
  sizes: [],
  featured: true,
  createdAt: new Date(),
  updatedAt: new Date(),
  translations: { ca: { name: 'Matalàs Visco', description: null } },
} as unknown as Product;

afterEach(cleanup);

const renderIn = (locale: Locale) =>
  render(
    <LanguageProvider locale={locale}>
      <ProductsContent products={[product]} activeCategory="" />
    </LanguageProvider>,
  );

describe('catalogue product cards', () => {
  it('label the category and "featured" in Catalan on Catalan pages', () => {
    renderIn('ca');
    const card = screen.getByRole('article');
    expect(card.textContent).toContain('Matalàs Visco');
    expect(card.textContent).toContain('Matalàs');
    expect(card.textContent).toContain('Destacat');
    expect(card.textContent).not.toContain('Colchón');
    expect(card.textContent).not.toContain('Destacado');
  });

  it('label them in Spanish on Spanish pages', () => {
    renderIn('es');
    const card = screen.getByRole('article');
    expect(card.textContent).toContain('Colchón');
    expect(card.textContent).toContain('Destacado');
  });
});

describe('beds category', () => {
  it('is called "Bases i somiers" / "Bases y somieres" on the cards and filters', () => {
    const bed = { ...product, category: 'BED', featured: false } as Product;
    for (const [locale, label] of [['ca', 'Bases i somiers'], ['es', 'Bases y somieres']] as const) {
      render(
        <LanguageProvider locale={locale}>
          <ProductsContent products={[bed]} activeCategory="" />
        </LanguageProvider>,
      );
      expect(screen.getByRole('article').textContent).toContain(label);
      expect(screen.getByRole('link', { name: label }).getAttribute('href')).toContain('category=BED');
      cleanup();
    }
  });
});
