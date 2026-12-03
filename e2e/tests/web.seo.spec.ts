import { expect, test } from '@playwright/test';

// What a crawler that doesn't run JavaScript gets: the raw HTML of each page (products come from the mock API server).

test('the catalogue HTML lists the products', async ({ request }) => {
  const html = await (await request.get('/products')).text();
  expect(html).toContain('Matalàs viscoelàstic d&#x27;alta densitat p1');
  // The card's labels in the page's language, not the shared component's Spanish default.
  expect(html).toContain('>Destacat<');
  expect(html).not.toContain('>Colchón<');
  expect(html).toContain('"@type":"FurnitureStore"');
});

test('the home HTML has the featured products and the FAQ', async ({ request }) => {
  const html = await (await request.get('/')).text();
  expect(html).toContain('href="/products/producto-p1"');
  expect(html).toContain('Botiga de matalassos a Valls');
  // The beds category is "Bases i somiers", and "llits" is still in the text and the picture's alt for search.
  expect(html).toContain('>Bases i somiers<');
  expect(html).toContain('alt="Bases i somiers: Llits, canapès i somiers articulats"');
  expect(html).toContain('"@type":"FAQPage"');
  expect(html).toContain('"name":"Puc provar els matalassos?"');
});

test('a product page has the product and its structured data', async ({ request }) => {
  const res = await request.get('/products/producto-p1');
  expect(res.status()).toBe(200);
  const html = await res.text();
  expect(html).toMatch(/<h1[^>]*>Matalàs viscoelàstic d&#x27;alta densitat p1<\/h1>/);
  expect(html).toContain('"@type":"AggregateOffer"');
});

test('unknown products and pages are a real 404, in both languages', async ({ request }) => {
  for (const path of ['/products/no-existeix', '/es/products/no-existe', '/no-existeix', '/es/no-existe', '/xx/products']) {
    expect((await request.get(path)).status(), path).toBe(404);
  }
});

test('the Spanish pages are in Spanish, with their own URL and hreflang', async ({ request }) => {
  const html = await (await request.get('/es/products')).text();
  expect(html).toContain('<html lang="es"');
  expect(html).toContain('<title>Catálogo de camas, colchones y almohadas | Fest Descans</title>');
  expect(html).toContain('<link rel="canonical" href="https://festdescans.com/es/products"/>');
  expect(html).toContain('<link rel="alternate" hrefLang="ca" href="https://festdescans.com/products"/>');
  expect(html).toContain('href="/es/products/producto-p1"');
  // The product's Spanish base name.
  expect(html).toContain('Colchón viscoelástico de alta densidad');

  const home = await (await request.get('/es')).text();
  expect(home).toContain('Tienda de colchones en Valls');
  // The FAQ comes from the API (edited in the back office), in the page's language.
  expect(home).toContain('¿Puedo probar los colchones?');
  expect(home).not.toContain('Puc provar els matalassos?');
});

test('the Catalan pages keep their URL and point to the Spanish version', async ({ request }) => {
  const html = await (await request.get('/products/producto-p1')).text();
  expect(html).toContain('<html lang="ca"');
  expect(html).toContain('<link rel="alternate" hrefLang="es" href="https://festdescans.com/es/products/producto-p1"/>');
  const ca = await request.get('/ca/products', { maxRedirects: 0 });
  expect(ca.status()).toBe(308);
  expect(ca.headers()['location']).toBe('/products');
});

test('the sitemap lists both languages', async ({ request }) => {
  const xml = await (await request.get('/sitemap.xml')).text();
  expect(xml).toContain('<loc>https://festdescans.com/es/products/producto-p1</loc>');
  expect(xml).toContain('hreflang="es"');
});

test('llms.txt lists the products', async ({ request }) => {
  const res = await request.get('/llms.txt');
  expect(res.status()).toBe(200);
  expect(await res.text()).toContain('(https://festdescans.com/products/producto-p1)');
});
