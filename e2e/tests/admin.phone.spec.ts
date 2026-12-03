import { expect, test } from '@playwright/test';
import { expectFitsPhone, loginAdmin, ME, mockApi } from './support';

test.beforeEach(async ({ page }) => {
  await mockApi(page);
});

test('login fits a phone', async ({ page }) => {
  await page.goto('/login');
  await expect(page.getByRole('button', { name: /Entrar|Iniciar/ })).toBeVisible();
  await expectFitsPhone(page);
});

const PAGES: [string, RegExp][] = [
  ['/dashboard', /Resumen/],
  ['/dashboard/products', /Productos/],
  ['/dashboard/products/new', /Nuevo producto/],
  ['/dashboard/products/p1/edit', /Editar/],
  ['/dashboard/contacts', /Contactos/],
  ['/dashboard/faqs', /Preguntas frecuentes/],
  ['/dashboard/notifications', /Notificaciones/],
  ['/dashboard/users', /Usuarios/],
  ['/dashboard/account', /Mi cuenta/],
];

for (const [path, heading] of PAGES) {
  test(`${path} fits a phone`, async ({ page }) => {
    await loginAdmin(page);
    await page.goto(path);
    await expect(page.getByRole('heading', { level: 1, name: heading })).toBeVisible();
    await expectFitsPhone(page);
  });
}

test('the menu opens from the header and reaches every section', async ({ page }) => {
  await loginAdmin(page);
  await page.goto('/dashboard');

  await page.getByRole('button', { name: /Menú/ }).click();
  const menu = page.getByRole('navigation', { name: 'Menú' });
  for (const label of ['Inicio', 'Productos', 'Contactos', 'Preguntas', 'Notificaciones', 'Usuarios', 'Mi cuenta']) {
    await expect(menu.getByRole('link', { name: new RegExp(label) })).toBeInViewport();
  }
  await expect(menu.getByRole('button', { name: /Cerrar sesión/ })).toBeInViewport();
  await expectFitsPhone(page);

  await menu.getByRole('link', { name: /Contactos/ }).click();
  await expect(page).toHaveURL(/\/dashboard\/contacts$/);
  await expect(page.getByRole('navigation', { name: 'Menú' })).toBeHidden();
});

test('product list actions are reachable', async ({ page }) => {
  await loginAdmin(page);
  await page.goto('/dashboard/products');
  const row = page.getByRole('row', { name: /p1/ });
  await expect(row.getByRole('link', { name: 'Editar' })).toBeInViewport();
  await expect(row.getByRole('button', { name: 'Eliminar' })).toBeInViewport();
});

test('the user list shows long emails', async ({ page }) => {
  await loginAdmin(page);
  await page.goto('/dashboard/users');
  await expect(page.getByText(ME.email).first()).toBeInViewport();
});

test('FAQ actions are reachable', async ({ page }) => {
  await loginAdmin(page);
  await page.goto('/dashboard/faqs');
  await expect(page.getByRole('button', { name: 'Nueva pregunta' })).toBeInViewport();
  for (const name of ['Bajar', 'Editar', 'Eliminar']) {
    await expect(page.getByRole('button', { name }).first()).toBeInViewport();
  }
  await page.getByRole('button', { name: 'Editar' }).first().click();
  await expect(page.getByRole('button', { name: 'Guardar' })).toBeVisible();
  await expectFitsPhone(page);
});
