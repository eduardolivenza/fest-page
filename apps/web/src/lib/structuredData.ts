import type { Faq, Product } from '@festpage/types';
import { localePath } from '@/i18n/locale';
import { messages, type Locale } from '@/i18n/messages';
import { localizeProduct } from '@/lib/localizeProduct';
import { SITE_URL } from '@/lib/site';
import { STORE } from '@/lib/store';

/**
 * schema.org data (JSON-LD) that tells search engines and AI assistants what the site is about: the shop (a local
 * business with address, hours and map), each product with its price, and the home page FAQ, in the page's language.
 */

type JsonLd = Record<string, unknown>;

/** The shop's id: other objects (products, FAQ) point to it instead of repeating it. */
export const STORE_ID = `${SITE_URL}/#store`;

function openingHours(days: string[], ranges: readonly (readonly [string, string])[]) {
  return ranges.map(([opens, closes]) => ({ '@type': 'OpeningHoursSpecification', dayOfWeek: days, opens, closes }));
}

export function storeJsonLd(locale: Locale): JsonLd {
  const t = messages[locale];
  return {
    '@context': 'https://schema.org',
    // No schema.org type for a mattress shop: FurnitureStore is the closest (Google lists it for bedding shops).
    '@type': 'FurnitureStore',
    '@id': STORE_ID,
    name: STORE.name,
    alternateName: `${STORE.name} — ${STORE.legalTagline}`,
    description: t.meta.description,
    slogan: `${t.home.brandStrip.line1} ${t.home.brandStrip.line2}`,
    url: `${SITE_URL}${localePath(locale, '/')}`,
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
    ],
    currenciesAccepted: 'EUR',
  };
}

/** No online checkout: every product is bought in the shop in Valls. */
const AVAILABILITY = 'https://schema.org/InStoreOnly';

export function productJsonLd(product: Product, locale: Locale): JsonLd {
  const p = localizeProduct(product, locale);
  const url = `${SITE_URL}${localePath(locale, `/products/${encodeURIComponent(p.slug)}`)}`;
  const prices = p.sizes.length > 0 ? p.sizes.map((s) => s.price) : [p.price];
  const low = Math.min(...prices);
  const high = Math.max(...prices);
  return {
    '@context': 'https://schema.org',
    '@type': 'Product',
    '@id': `${url}#product`,
    name: p.name,
    ...(p.description?.trim() ? { description: p.description.trim() } : {}),
    category: messages[locale].product.categories[p.category],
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
            availability: AVAILABILITY,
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
            availability: AVAILABILITY,
            url,
            seller: { '@id': STORE_ID },
          },
  };
}

/** The home page FAQ (from the API, edited in the back office) in `locale`. */
export function faqJsonLd(locale: Locale, faqs: Faq[]): JsonLd {
  return {
    '@context': 'https://schema.org',
    '@type': 'FAQPage',
    '@id': `${SITE_URL}${localePath(locale, '/')}#faq`,
    inLanguage: locale,
    about: { '@id': STORE_ID },
    mainEntity: faqs.map((faq) => faq[locale]).map(({ question: q, answer: a }) => ({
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
