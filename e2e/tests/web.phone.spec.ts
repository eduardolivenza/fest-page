import { expect, test } from '@playwright/test';
import { expectFitsPhone, mockApi } from './support';

test.beforeEach(async ({ page }) => {
  await mockApi(page);
});

const CATALAN = ['/', '/products', '/products/producto-p1', '/contact'];
// The same pages in Spanish (/es/...): longer texts, same layout.
const PAGES = [...CATALAN, ...CATALAN.map((p) => (p === '/' ? '/es' : `/es${p}`))];

for (const path of PAGES) {
  test(`${path} fits a phone`, async ({ page }) => {
    await page.goto(path);
    await expect(page.getByRole('heading', { level: 1 }).first()).toBeVisible();
    await expectFitsPhone(page);
  });
}

test('the header links are reachable', async ({ page }) => {
  await page.goto('/');
  const header = page.getByRole('banner');
  for (const link of await header.getByRole('link').all()) {
    await expect(link).toBeInViewport();
  }
});

test('the language switch goes to the same page in Spanish and back', async ({ page }) => {
  await page.goto('/products?category=MATTRESS');
  await page.getByRole('link', { name: 'Español' }).click();
  await expect(page).toHaveURL(/\/es\/products\?category=MATTRESS$/);
  await expect(page.locator('html')).toHaveAttribute('lang', 'es');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Catálogo');

  await page.getByRole('link', { name: 'Català' }).click();
  await expect(page).toHaveURL(/\/products\?category=MATTRESS$/);
  await expect(page.locator('html')).toHaveAttribute('lang', 'ca');
});

test('the header stays on screen while scrolling and the logo goes home', async ({ page }) => {
  for (const [start, home] of [['/products', '/'], ['/es/products', '/es']] as const) {
    await page.goto(start);
    await page.mouse.wheel(0, 2000);
    await page.waitForFunction(() => window.scrollY > 500);
    const header = page.getByRole('banner');
    await expect(header.getByRole('link', { name: /Catàleg|Catálogo/ })).toBeInViewport();
    await header.getByRole('link', { name: /inici/ }).click();
    await expect(page).toHaveURL(new RegExp(`${home === '/' ? '/' : '/es'}$`));
    await expect(page.getByRole('heading', { level: 1 })).toContainText(/DORM BÉ|DUERME BIEN|DESCANSA/);
  }
});
