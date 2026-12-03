import { expect, test } from '@playwright/test';

// What a crawler that doesn't run JavaScript gets: the raw HTML of each page (products come from the mock API server).

test('the catalogue HTML lists the products', async ({ request }) => {
  const html = await (await request.get('/products')).text();
  expect(html).toContain('Matalàs viscoelàstic d&#x27;alta densitat p1');
  expect(html).toContain('"@type":"FurnitureStore"');
});

test('the home HTML has the featured products and the FAQ', async ({ request }) => {
  const html = await (await request.get('/')).text();
  expect(html).toContain('href="/products/producto-p1"');
  expect(html).toContain('Botiga de matalassos a Valls');
  expect(html).toContain('"@type":"FAQPage"');
});

test('a product page has the product and its structured data', async ({ request }) => {
  const res = await request.get('/products/producto-p1');
  expect(res.status()).toBe(200);
  const html = await res.text();
  expect(html).toMatch(/<h1[^>]*>Matalàs viscoelàstic d&#x27;alta densitat p1<\/h1>/);
  expect(html).toContain('"@type":"AggregateOffer"');
});

test('an unknown product is a real 404', async ({ request }) => {
  expect((await request.get('/products/no-existeix')).status()).toBe(404);
});

test('llms.txt lists the products', async ({ request }) => {
  const res = await request.get('/llms.txt');
  expect(res.status()).toBe(200);
  expect(await res.text()).toContain('(https://festdescans.com/products/producto-p1)');
});
