import { expect, type Page, type Route } from '@playwright/test';

// Long, realistic values: if these fit on a phone, normal data does too.
const LONG_EMAIL = 'administracion.tienda.valls@festdescans-mobiliari.com';
const LONG_NAME = 'Colchón viscoelástico de alta densidad con núcleo de muelles ensacados';
const T = '2026-11-20T10:00:00.000Z';

/** A 1×1 PNG served for every product picture. */
const PIXEL = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==',
  'base64',
);

function product(id: string, featured: boolean) {
  return {
    id,
    name: `${LONG_NAME} ${id}`,
    slug: `producto-${id}`,
    description: 'Firmeza media, transpirable y con tejido desenfundable. '.repeat(4).trim(),
    price: 1299.9,
    category: 'MATTRESS',
    featured,
    images: [1, 2, 3].map((n) => ({
      id: `${id}-img${n}`, url: `https://media.test/${id}-${n}.png`, alt: null, position: n - 1, productId: id,
    })),
    sizes: [[90, 190, 499.9], [135, 190, 699.9], [150, 200, 849.9], [180, 200, 1099.9]].map(([w, l, p], i) => ({
      id: `${id}-s${i}`, width: w, length: l, price: p, productId: id,
    })),
    translations: { ca: { name: `Matalàs viscoelàstic d'alta densitat ${id}`, description: null } },
    createdAt: T,
    updatedAt: T,
  };
}

const PRODUCTS = ['p1', 'p2', 'p3', 'p4'].map((id, i) => product(id, i < 2));
const page = <V>(data: V[]) => ({ data, total: data.length, page: 1, pageSize: 50, totalPages: 1 });

export const ME = { id: 'a1', email: LONG_EMAIL, name: 'Administración', role: 'ADMIN', createdAt: T };
const USERS = [ME, { id: 'u1', email: 'dependienta.de.tarde@festdescans.com', name: 'Dependienta de tarde', role: 'USER', createdAt: T }];
const CONTACTS = [
  { id: 'c1', name: 'Maria Antònia Puig i Ferrer', email: LONG_EMAIL, phone: '+34 600 000 000',
    message: 'Bon dia, voldria saber si teniu el matalàs de 150x200 en estoc i quan el podríeu portar a Valls. '.repeat(2),
    read: false, createdAt: T },
  { id: 'c2', name: 'Pere', email: 'pere@example.com', phone: null, message: 'Gràcies!', read: true, createdAt: T },
];
const RECIPIENTS = [{ id: 'r1', email: LONG_EMAIL, createdAt: T }];
const FAQS = [
  {
    id: 'f1', position: 0,
    ca: { question: 'Porteu els matalassos i els llits a domicili, també fora de Valls i de l\'Alt Camp?',
      answer: 'Sí. Et portem la compra a casa i te la muntem. '.repeat(5).trim() },
    es: { question: '¿Lleváis los colchones y las camas a domicilio, también fuera de Valls y del Alt Camp?',
      answer: 'Sí. Te llevamos la compra a casa y te la montamos. '.repeat(5).trim() },
    createdAt: T, updatedAt: T,
  },
  {
    id: 'f2', position: 1,
    ca: { question: 'Puc provar els matalassos?', answer: 'Sí, a la botiga.' },
    es: { question: '¿Puedo probar los colchones?', answer: 'Sí, en la tienda.' },
    createdAt: T, updatedAt: T,
  },
];

/**
 * What the mocked API answers to a request: the fixtures above, or a 404. Used by the browser mock (`mockApi`) and by
 * the mock server the web app's server-side rendering calls (`mock-api-server.ts`).
 */
export function apiAnswer(method: string, url: URL): { status: number; body: unknown } {
  const path = url.pathname;
  const ok = (body: unknown) => ({ status: 200, body });
  if (method !== 'GET') return ok({});
  if (path === '/api/admin/auth/me') return ok(ME);
  if (path === '/api/admin/users') return ok(USERS);
  if (path === '/api/admin/contacts') return ok(page(CONTACTS));
  if (path === '/api/admin/notification-recipients') return ok(RECIPIENTS);
  if (path === '/api/faqs' || path === '/api/admin/faqs') return ok(FAQS);
  if (path === '/api/admin/products' || path === '/api/products') {
    return ok(page(url.searchParams.get('featured') ? PRODUCTS.filter((x) => x.featured) : PRODUCTS));
  }
  const one = PRODUCTS.find((x) => path.endsWith(`/${x.id}`) || path.endsWith(`/${x.slug}`));
  if (one) return ok(one);
  return { status: 404, body: { message: 'Not found' } };
}

/** Answers every API call the two apps make from the browser with the fixtures above; nothing reaches a real API. */
export async function mockApi(p: Page) {
  await p.route('https://media.test/**', (route) => route.fulfill({ contentType: 'image/png', body: PIXEL }));
  await p.route('https://challenges.cloudflare.com/**', (route) => route.abort());
  await p.route(/\/api\//, (route: Route) => {
    const { status, body } = apiAnswer(route.request().method(), new URL(route.request().url()));
    return route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(body) });
  });
}

/** Logs the admin app in (any token works: the API is mocked). */
export async function loginAdmin(p: Page) {
  await p.addInitScript(() => localStorage.setItem('admin_token', 'e2e-token'));
}

/**
 * The page fits the phone: no horizontal page scroll, and no visible element sticks out of the screen unless it is
 * inside a container the user can scroll sideways (overflow-x: auto/scroll), and no control (link, button, field)
 * is cut off by a parent with `overflow: hidden`: the user could not reach it.
 */
export async function expectFitsPhone(p: Page) {
  await p.waitForLoadState('networkidle');
  const problems = await p.evaluate(() => {
    const width = document.documentElement.clientWidth;
    const out: string[] = [];
    if (document.documentElement.scrollWidth > width + 1) {
      out.push(`page scrolls sideways: ${document.documentElement.scrollWidth}px wide on a ${width}px screen`);
    }
    const sticksOut = new Set<Element>();
    for (const el of Array.from(document.body.querySelectorAll('*'))) {
      const r = el.getBoundingClientRect();
      if (r.width <= 1 || r.height <= 1) continue; // hidden or sr-only
      if (r.left >= -1 && r.right <= width + 1) continue;
      const style = getComputedStyle(el);
      if (style.visibility === 'hidden' || style.position === 'fixed') continue;
      let scrollable = false;
      for (let a = el.parentElement; a && a !== document.body; a = a.parentElement) {
        const ox = getComputedStyle(a).overflowX;
        if (ox === 'auto' || ox === 'scroll') { scrollable = true; break; }
      }
      if (!scrollable) sticksOut.add(el);
    }
    for (const el of sticksOut) {
      if (el.parentElement && sticksOut.has(el.parentElement)) continue; // report the outermost only
      const r = el.getBoundingClientRect();
      const name = el.tagName.toLowerCase() + (el.id ? `#${el.id}` : '');
      const text = (el.textContent ?? '').trim().replace(/\s+/g, ' ').slice(0, 40);
      out.push(`${name} "${text}" spans ${Math.round(r.left)}..${Math.round(r.right)}px on a ${width}px screen`);
    }
    // Controls cut off by a parent that clips its content (overflow hidden/clip) are unreachable too.
    for (const el of Array.from(document.body.querySelectorAll('a, button, input, select, textarea, label'))) {
      const r = el.getBoundingClientRect();
      if (r.width <= 1 || r.height <= 1) continue;
      for (let a = el.parentElement; a && a !== document.body; a = a.parentElement) {
        const ox = getComputedStyle(a).overflowX;
        if (ox === 'visible') continue;
        if (ox === 'auto' || ox === 'scroll') break;
        const box = a.getBoundingClientRect();
        if (r.left < box.left - 1 || r.right > box.right + 1) {
          const text = (el.textContent || el.getAttribute('aria-label') || '').trim().slice(0, 40);
          out.push(`${el.tagName.toLowerCase()} "${text}" is cut off by its container (${Math.round(r.right - box.right)}px)`);
          break;
        }
      }
    }
    return out;
  });
  expect(problems, 'elements outside a phone screen or cut off').toEqual([]);
}
