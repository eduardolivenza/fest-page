import { describe, expect, it } from 'vitest';
import type { Product } from '@festpage/types';
import { localizeProduct } from '@/lib/localizeProduct';

const product = (translations?: Product['translations']): Product => ({
  id: 'p1',
  name: 'Colchón Confort',
  slug: 'colchon-confort',
  description: 'Firme y transpirable',
  price: 499.9,
  category: 'MATTRESS',
  images: [],
  sizes: [],
  featured: false,
  createdAt: new Date(0),
  updatedAt: new Date(0),
  translations,
});

describe('localizeProduct', () => {
  it('shows the Catalan text in Catalan', () => {
    const p = localizeProduct(product({ ca: { name: 'Matalàs Confort', description: 'Ferm i transpirable' } }), 'ca');
    expect(p.name).toBe('Matalàs Confort');
    expect(p.description).toBe('Ferm i transpirable');
  });

  it('shows the Spanish base text in Spanish', () => {
    const p = localizeProduct(product({ ca: { name: 'Matalàs Confort', description: 'Ferm' } }), 'es');
    expect(p.name).toBe('Colchón Confort');
    expect(p.description).toBe('Firme y transpirable');
  });

  it('falls back to Spanish field by field when Catalan is missing', () => {
    expect(localizeProduct(product({ ca: { name: null, description: 'Ferm' } }), 'ca')).toMatchObject({
      name: 'Colchón Confort',
      description: 'Ferm',
    });
    expect(localizeProduct(product({}), 'ca').name).toBe('Colchón Confort');
    expect(localizeProduct(product(undefined), 'ca').name).toBe('Colchón Confort');
  });
});
