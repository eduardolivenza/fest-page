import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import DashboardLayout from '@/app/dashboard/layout';
import { apiFetch } from '@/lib/api';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));
vi.mock('next/navigation', () => ({
  useRouter: () => ({ replace: vi.fn(), push: vi.fn() }),
  usePathname: () => '/dashboard/products',
}));
vi.mock('next/image', () => ({ default: (props: { alt: string }) => <img alt={props.alt} /> }));
const api = vi.mocked(apiFetch);

beforeEach(() => {
  localStorage.setItem('admin_token', 'token');
  api.mockReset();
  api.mockResolvedValue({ id: 'a1', email: 'admin@festdescans.com', name: 'Admin', role: 'ADMIN' });
});

afterEach(() => {
  cleanup();
  localStorage.clear();
});

describe('dashboard layout on a phone', () => {
  it('opens and closes the menu from the header', async () => {
    render(<DashboardLayout><p>contenido</p></DashboardLayout>);

    const toggle = screen.getByRole('button', { name: /Menú/ });
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    expect(screen.queryByRole('navigation', { name: 'Menú' })).toBeNull();

    fireEvent.click(toggle);
    const menu = screen.getByRole('navigation', { name: 'Menú' });
    expect(within(menu).getByRole('link', { name: /Productos/ }).getAttribute('aria-current')).toBe('page');
    expect(await within(menu).findByRole('link', { name: /Usuarios/ })).toBeTruthy();
    expect(within(menu).getByRole('button', { name: /Cerrar sesión/ })).toBeTruthy();

    fireEvent.click(within(menu).getByRole('link', { name: /Contactos/ }));
    expect(screen.queryByRole('navigation', { name: 'Menú' })).toBeNull();
  });
});
