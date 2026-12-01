import { expect, test } from '@playwright/test';
import { expectFitsPhone, mockApi } from './support';

test.beforeEach(async ({ page }) => {
  await mockApi(page);
});

const PAGES = ['/', '/products', '/products/producto-p1', '/contact'];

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
