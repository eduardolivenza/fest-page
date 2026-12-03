import type { Product } from '@festpage/types';
import { messages } from '@/i18n/messages';
import { fetchAllProducts } from '@/lib/api';
import { localizeProduct } from '@/lib/localizeProduct';
import { SITE_URL } from '@/lib/site';
import { STORE } from '@/lib/store';

// Built on each request so new products show up without a new image.
export const dynamic = 'force-dynamic';

const ca = messages.ca;
const es = messages.es;

function productLine(product: Product): string {
  const p = localizeProduct(product, 'ca');
  const prices = p.sizes.length > 0 ? p.sizes.map((s) => s.price) : [p.price];
  const from = Math.min(...prices).toLocaleString('ca-ES', { style: 'currency', currency: 'EUR' });
  const price = p.sizes.length > 0 ? `${ca.product.from.toLowerCase()} ${from}` : from;
  // The Spanish base name too, so a question in Spanish finds it.
  const names = p.name === product.name ? p.name : `${p.name} (${product.name})`;
  return `- [${names}](${SITE_URL}/products/${encodeURIComponent(p.slug)}): ${ca.product.categories[p.category]}, ${price}`;
}

/** Plain-text summary of the shop for AI assistants (https://llmstxt.org): who, where, when, what. */
export async function GET(): Promise<Response> {
  const products = await fetchAllProducts().catch((error: unknown) => {
    console.warn('llms.txt: products unavailable', error);
    return [];
  });
  const faq = (items: Record<string, { q: string; a: string }>) => Object.values(items).map(({ q, a }) => `- ${q} ${a}`);

  const text = [
    `# ${STORE.name}`,
    '',
    `> ${ca.home.about.text1}`,
    '',
    `${es.home.about.title}: ${es.home.about.text1}`,
    '',
    '## Botiga / Tienda',
    '',
    `- Adreça / Dirección: ${STORE.street}, ${STORE.postalCode} ${STORE.locality} (${STORE.region}), Espanya`,
    `- Telèfon / Teléfono: ${STORE.phone}`,
    `- Correu / Email: ${STORE.email}`,
    `- Horari / Horario: ${ca.home.faq.items.hours.a}`,
    `- Mapa: ${STORE.mapsUrl}`,
    `- Google: ${STORE.googleBusinessUrl}`,
    `- Idiomes / Idiomas: català, castellano`,
    '',
    '## Pàgines / Páginas',
    '',
    `- [Inici / Inicio](${SITE_URL}/): ${ca.meta.description} / ${es.meta.description}`,
    `- [Catàleg / Catálogo](${SITE_URL}/products): llits, matalassos i coixins amb preus / camas, colchones y almohadas con precios`,
    `- [Contacte / Contacto](${SITE_URL}/contact): formulari de contacte, mapa i horari`,
    '',
    '## Preguntes freqüents',
    '',
    ...faq(ca.home.faq.items),
    '',
    '## Preguntas frecuentes',
    '',
    ...faq(es.home.faq.items),
    '',
    ...(products.length > 0 ? ['## Productes / Productos', '', ...products.map(productLine), ''] : []),
  ].join('\n');

  return new Response(text, { headers: { 'Content-Type': 'text/plain; charset=utf-8' } });
}
