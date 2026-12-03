import { afterEach, describe, expect, it, vi } from 'vitest';
import type { Product } from '@festpage/types';
import { productMetadata } from '@/lib/productMetadata';
import { generateMetadata } from '@/app/[locale]/products/[slug]/page';

const product = (over: Partial<Product> = {}): Product =>
  ({
    id: 'p1',
    name: 'Colchón Visco Confort',
    slug: 'colchon-visco-confort',
    description: 'Colchón viscoelástico de firmeza media.',
    price: 499,
    category: 'MATTRESS',
    images: [{ id: 'i1', url: 'https://api.festdescans.com/media/a.jpg', alt: null, position: 0 }],
    sizes: [],
    featured: false,
    createdAt: new Date(),
    updatedAt: new Date(),
    translations: { ca: { name: 'Matalàs Visco Confort', description: 'Matalàs viscoelàstic de fermesa mitjana.' } },
    ...over,
  }) as Product;

const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status });

afterEach(() => vi.unstubAllGlobals());

describe('productMetadata', () => {
  it('uses the Catalan name and description, with the first picture for sharing', () => {
    const meta = productMetadata(product(), 'ca');
    expect(meta.title).toBe('Matalàs Visco Confort');
    expect(meta.description).toBe('Matalàs viscoelàstic de fermesa mitjana.');
    expect(meta.alternates?.canonical).toBe('/products/colchon-visco-confort');
    expect(meta.alternates?.languages).toEqual({
      ca: '/products/colchon-visco-confort',
      es: '/es/products/colchon-visco-confort',
      'x-default': '/products/colchon-visco-confort',
    });
    expect(meta.openGraph?.images).toEqual([
      { url: 'https://api.festdescans.com/media/a.jpg', alt: 'Matalàs Visco Confort' },
    ]);
  });

  it('uses the Spanish text and URL on the Spanish page', () => {
    const meta = productMetadata(product(), 'es');
    expect(meta.title).toBe('Colchón Visco Confort');
    expect(meta.alternates?.canonical).toBe('/es/products/colchon-visco-confort');
    expect(meta.openGraph).toMatchObject({ locale: 'es_ES', url: '/es/products/colchon-visco-confort' });
  });

  it('falls back to the Spanish text when there is no translation', () => {
    const meta = productMetadata(product({ translations: undefined }), 'ca');
    expect(meta.title).toBe('Colchón Visco Confort');
    expect(meta.description).toBe('Colchón viscoelástico de firmeza media.');
  });

  it('writes a category sentence when the product has no description', () => {
    const meta = productMetadata(product({ description: null, translations: undefined, images: [] }), 'ca');
    expect(meta.description).toMatch(/^Matalàs a Fest Descans/);
    expect(meta.openGraph?.images).toBeUndefined();
  });

  it('shortens long descriptions on a word boundary, on one line', () => {
    const long = `Primera línia.\n\n${'paraula '.repeat(60)}`;
    const meta = productMetadata(product({ translations: { ca: { name: null, description: long } } }), 'ca');
    expect(meta.description!.length).toBeLessThanOrEqual(155);
    expect(meta.description).not.toContain('\n');
    expect(meta.description).toMatch(/paraula…$/);
  });
});

describe('product page generateMetadata', () => {
  it('keeps the site defaults (only the canonical) when the product is unknown', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ message: 'Product not found' }, 404)));
    const meta = await generateMetadata({ params: Promise.resolve({ locale: 'ca', slug: 'nope' }) });
    expect(meta).toEqual({
      alternates: { canonical: '/products/nope', languages: { ca: '/products/nope', es: '/es/products/nope', 'x-default': '/products/nope' } },
    });
  });

  it('keeps the site defaults when the API is unreachable', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('fetch failed')));
    const meta = await generateMetadata({ params: Promise.resolve({ locale: 'ca', slug: 'x' }) });
    expect(meta.title).toBeUndefined();
  });

  it('uses the product when the API has it', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json(product())));
    const meta = await generateMetadata({ params: Promise.resolve({ locale: 'ca', slug: 'colchon-visco-confort' }) });
    expect(meta.title).toBe('Matalàs Visco Confort');
  });
});
