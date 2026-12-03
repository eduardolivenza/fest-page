import type { Faq, Product } from '@festpage/types';
import { localePath } from '@/i18n/locale';
import { messages } from '@/i18n/messages';
import { fetchAllProducts, fetchFaqs } from '@/lib/api';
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
  const path = `/products/${encodeURIComponent(p.slug)}`;
  // Both languages: the Spanish base name and page too, so a question in Spanish finds it.
  return `- [${p.name}](${SITE_URL}${path}) · [${product.name}](${SITE_URL}${localePath('es', path)}): ${ca.product.categories[p.category]} / ${es.product.categories[p.category]}, ${price}`;
}

/** Opening hours from STORE, e.g. "Dl–Dv / L–V 10:00–14:00, 16:30–20:00; Ds / S 10:00–14:00". */
function hours(): string {
  const ranges = (r: readonly (readonly [string, string])[]) => r.map(([a, b]) => `${a}–${b}`).join(', ');
  return `Dl–Dv / L–V ${ranges(STORE.hours.weekdays)}; Ds / S ${ranges(STORE.hours.saturday)}; Dg / D tancat / cerrado`;
}

/** Plain-text summary of the shop for AI assistants (https://llmstxt.org): who, where, when, what. */
export async function GET(): Promise<Response> {
  const [products, faqs] = await Promise.all([
    fetchAllProducts().catch((error: unknown) => {
      console.warn('llms.txt: products unavailable', error);
      return [];
    }),
    fetchFaqs().catch((error: unknown): Faq[] => {
      console.warn('llms.txt: FAQ unavailable', error);
      return [];
    }),
  ]);
  const faq = (locale: 'ca' | 'es', title: string) =>
    faqs.length > 0
      ? [`## ${title}`, '', ...faqs.map((f) => `- ${f[locale].question} ${f[locale].answer.replace(/\s+/g, ' ')}`), '']
      : [];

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
    `- Horari / Horario: ${hours()}`,
    `- Mapa: ${STORE.mapsUrl}`,
    `- Google: ${STORE.googleBusinessUrl}`,
    `- Idiomes / Idiomas: català, castellano`,
    '',
    '## Pàgines / Páginas',
    '',
    `- [Inici](${SITE_URL}/): ${ca.meta.description}`,
    `- [Inicio](${SITE_URL}/es): ${es.meta.description}`,
    `- [Catàleg](${SITE_URL}/products) · [Catálogo](${SITE_URL}/es/products): ${ca.products.metaTitle.toLowerCase()} / ${es.products.metaTitle.toLowerCase()}, amb preus / con precios`,
    `- [Contacte](${SITE_URL}/contact) · [Contacto](${SITE_URL}/es/contact): formulari, mapa i horari / formulario, mapa y horario`,
    '',
    ...faq('ca', ca.home.faq.title),
    ...faq('es', es.home.faq.title),
    ...(products.length > 0 ? ['## Productes / Productos', '', ...products.map(productLine), ''] : []),
  ].join('\n');

  return new Response(text, { headers: { 'Content-Type': 'text/plain; charset=utf-8' } });
}
