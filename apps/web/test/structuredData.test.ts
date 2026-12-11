import { afterEach, describe, expect, it, vi } from 'vitest';
import type { Faq, Product } from '@festpage/types';
import { faqJsonLd, productJsonLd, serializeJsonLd, STORE_ID, storeJsonLd } from '@/lib/structuredData';
import { GET as llmsTxt } from '@/app/llms.txt/route';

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

const FAQS = [
  {
    id: 'f1',
    position: 0,
    ca: { question: 'Puc provar els matalassos?', answer: 'Sí, a la botiga.' },
    es: { question: '¿Puedo probar los colchones?', answer: 'Sí, en la tienda.' },
    createdAt: new Date(),
    updatedAt: new Date(),
  },
] as Faq[];

const size = (width: number, length: number, price: number) => ({ id: `${width}`, width, length, price, productId: 'p1' });

afterEach(() => vi.unstubAllGlobals());

describe('structured data', () => {
  it('describes the shop as a local business in Valls with its hours', () => {
    const store = storeJsonLd('ca');
    expect(store).toMatchObject({
      '@type': 'FurnitureStore',
      '@id': STORE_ID,
      name: 'Fest Descans',
      telephone: '+34977608088',
      address: { streetAddress: 'Carrer Lluís Homs, 3 (Local 1G1)', postalCode: '43800', addressLocality: 'Valls' },
    });
    expect(store['openingHoursSpecification']).toEqual([
      expect.objectContaining({ dayOfWeek: expect.arrayContaining(['Monday', 'Friday']), opens: '09:00', closes: '13:00' }),
      expect.objectContaining({ opens: '17:00', closes: '19:00' }),
    ]);
  });

  it('gives a product its Catalan name, pictures and a single price', () => {
    expect(productJsonLd(product(), 'ca')).toMatchObject({
      '@type': 'Product',
      name: 'Matalàs Visco Confort',
      category: 'Matalàs',
      image: ['https://api.festdescans.com/media/a.jpg'],
      offers: {
        '@type': 'Offer',
        price: 499,
        priceCurrency: 'EUR',
        availability: 'https://schema.org/InStoreOnly',
        seller: { '@id': STORE_ID },
      },
    });
  });

  it('gives a product with sizes its price range', () => {
    const ld = productJsonLd(product({ sizes: [size(90, 190, 399), size(150, 190, 699)] }), 'ca');
    expect(ld['offers']).toMatchObject({
      '@type': 'AggregateOffer',
      lowPrice: 399,
      highPrice: 699,
      offerCount: 2,
      availability: 'https://schema.org/InStoreOnly',
    });
    expect(ld['size']).toEqual(['90 × 190 cm', '150 × 190 cm']);
  });

  it('is in Spanish, with the Spanish URL, on Spanish pages', () => {
    expect(storeJsonLd('es')).toMatchObject({ url: 'https://festdescans.com/es' });
    expect(productJsonLd(product(), 'es')).toMatchObject({
      name: 'Colchón Visco Confort',
      category: 'Colchón',
      url: 'https://festdescans.com/es/products/colchon-visco-confort',
    });
    expect(faqJsonLd('es', FAQS)['mainEntity']).toEqual([
      { '@type': 'Question', name: '¿Puedo probar los colchones?', acceptedAnswer: { '@type': 'Answer', text: 'Sí, en la tienda.' } },
    ]);
  });

  it('lists every FAQ question with its answer', () => {
    const faq = faqJsonLd('ca', FAQS);
    expect(faq['@type']).toBe('FAQPage');
    expect(faq['mainEntity']).toEqual([
      { '@type': 'Question', name: 'Puc provar els matalassos?', acceptedAnswer: { '@type': 'Answer', text: 'Sí, a la botiga.' } },
    ]);
  });

  it('cannot close the <script> tag it is written in', () => {
    const json = serializeJsonLd(productJsonLd(product({ description: '</script><script>alert(1)</script>', translations: {} }), 'ca'));
    expect(json).not.toContain('</script>');
    expect(JSON.parse(json).description).toBe('</script><script>alert(1)</script>');
  });
});

describe('llms.txt', () => {
  it('summarises the shop, the FAQ and the products with their price', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation(async (url: string) =>
        new Response(
          JSON.stringify(
            url.endsWith('/api/faqs')
              ? FAQS
              : {
                  data: [product({ sizes: [size(90, 190, 399), size(150, 190, 699)] })],
                  total: 1,
                  page: 1,
                  pageSize: 50,
                  totalPages: 1,
                },
          ),
        ),
      ),
    );
    const res = await llmsTxt();
    const text = await res.text();
    expect(res.headers.get('content-type')).toContain('text/plain');
    expect(text).toMatch(/^# Fest Descans\n/);
    expect(text).toContain('Carrer Lluís Homs, 3 (Local 1G1), 43800 Valls');
    expect(text).toContain('Tienda de colchones en Valls');
    expect(text).toContain('Horari / Horario: Dl–Dv / L–V 09:00–13:00, 17:00–19:00; Ds–Dg / S–D tancat / cerrado');
    expect(text).toContain('## Preguntes freqüents\n\n- Puc provar els matalassos? Sí, a la botiga.');
    expect(text).toContain('## Preguntas frecuentes\n\n- ¿Puedo probar los colchones? Sí, en la tienda.');
    expect(text).toContain(
      '- [Matalàs Visco Confort](https://festdescans.com/products/colchon-visco-confort) · [Colchón Visco Confort](https://festdescans.com/es/products/colchon-visco-confort): Matalàs / Colchón, des de 399,00',
    );
  });

  it('still answers when the API is down', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('fetch failed')));
    const text = await (await llmsTxt()).text();
    expect(text).toContain('# Fest Descans');
    expect(text).not.toContain('## Productes');
    expect(text).not.toContain('## Preguntes');
  });
});
