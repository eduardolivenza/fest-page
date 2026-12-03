import type { Product } from '@festpage/types';
import { messages } from '@/i18n/messages';
import { localizeProduct } from '@/lib/localizeProduct';
import { SITE_URL } from '@/lib/site';
import { STORE } from '@/lib/store';

/**
 * schema.org data (JSON-LD) that tells search engines and AI assistants what the site is about: the shop (a local
 * business with address, hours and map), each product with its price, and the home page FAQ. Catalan, like the
 * rest of the metadata (see arch-i18n).
 */

type JsonLd = Record<string, unknown>;

/** The shop's id: other objects (products, FAQ) point to it instead of repeating it. */
export const STORE_ID = `${SITE_URL}/#store`;

const ca = messages.ca;

function openingHours(days: string[], ranges: readonly (readonly [string, string])[]) {
  return ranges.map(([opens, closes]) => ({ '@type': 'OpeningHoursSpecification', dayOfWeek: days, opens, closes }));
}

export function storeJsonLd(): JsonLd {
  return {
    '@context': 'https://schema.org',
    // No schema.org type for a mattress shop: FurnitureStore is the closest (Google lists it for bedding shops).
    '@type': 'FurnitureStore',
    '@id': STORE_ID,
    name: STORE.name,
    alternateName: `${STORE.name} — ${STORE.legalTagline}`,
    description: ca.meta.description,
    slogan: `${ca.home.brandStrip.line1} ${ca.home.brandStrip.line2}`,
    url: `${SITE_URL}/`,
    logo: `${SITE_URL}/Logo.PNG`,
    image: [`${SITE_URL}/store/facade-1.jpg`, `${SITE_URL}/store/interior-1.jpg`],
    telephone: STORE.phone.replace(/\s/g, ''),
    email: STORE.email,
    foundingDate: String(STORE.foundingYear),
    address: {
      '@type': 'PostalAddress',
      streetAddress: STORE.street,
      postalCode: STORE.postalCode,
      addressLocality: STORE.locality,
      addressRegion: STORE.region,
      addressCountry: STORE.country,
    },
    geo: { '@type': 'GeoCoordinates', ...STORE.geo },
    hasMap: STORE.mapsUrl,
    sameAs: [STORE.googleBusinessUrl],
    areaServed: [
      { '@type': 'City', name: 'Valls' },
      { '@type': 'AdministrativeArea', name: 'Alt Camp' },
      { '@type': 'AdministrativeArea', name: 'Tarragona' },
    ],
    knowsLanguage: ['ca', 'es'],
    openingHoursSpecification: [
      ...openingHours(['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday'], STORE.hours.weekdays),
      ...openingHours(['Saturday'], STORE.hours.saturday),
    ],
    currenciesAccepted: 'EUR',
  };
}

export function productJsonLd(product: Product): JsonLd {
  const p = localizeProduct(product, 'ca');
  const url = `${SITE_URL}/products/${encodeURIComponent(p.slug)}`;
  const prices = p.sizes.length > 0 ? p.sizes.map((s) => s.price) : [p.price];
  const low = Math.min(...prices);
  const high = Math.max(...prices);
  return {
    '@context': 'https://schema.org',
    '@type': 'Product',
    '@id': `${url}#product`,
    name: p.name,
    ...(p.description?.trim() ? { description: p.description.trim() } : {}),
    category: ca.product.categories[p.category],
    url,
    ...(p.images.length > 0 ? { image: p.images.map((i) => i.url) } : {}),
    ...(p.sizes.length > 0 ? { size: p.sizes.map((s) => `${s.width} × ${s.length} cm`) } : {}),
    offers:
      low === high
        ? {
            '@type': 'Offer',
            price: low,
            priceCurrency: 'EUR',
            itemCondition: 'https://schema.org/NewCondition',
            url,
            seller: { '@id': STORE_ID },
          }
        : {
            '@type': 'AggregateOffer',
            lowPrice: low,
            highPrice: high,
            offerCount: prices.length,
            priceCurrency: 'EUR',
            itemCondition: 'https://schema.org/NewCondition',
            url,
            seller: { '@id': STORE_ID },
          },
  };
}

export function faqJsonLd(): JsonLd {
  return {
    '@context': 'https://schema.org',
    '@type': 'FAQPage',
    '@id': `${SITE_URL}/#faq`,
    about: { '@id': STORE_ID },
    mainEntity: Object.values(ca.home.faq.items).map(({ q, a }) => ({
      '@type': 'Question',
      name: q,
      acceptedAnswer: { '@type': 'Answer', text: a },
    })),
  };
}

/** Escapes `<` so text from the catalogue can't close the <script> tag the JSON goes in. */
export function serializeJsonLd(data: JsonLd): string {
  return JSON.stringify(data).replace(/</g, '\\u003c');
}
